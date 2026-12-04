package com.example.core

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface PlayBillingOutcome {
    data class Purchased(val productId: String, val purchaseToken: String, val orderId: String?) : PlayBillingOutcome
    data object Cancelled : PlayBillingOutcome
    data class Pending(val message: String) : PlayBillingOutcome
    data class Error(val message: String) : PlayBillingOutcome
}

class PlayBillingManager(context: Context) {

    private var pendingCallback: ((PlayBillingOutcome) -> Unit)? = null

    private val purchasesListener = PurchasesUpdatedListener { billingResult, purchases ->
        val callback = pendingCallback
        pendingCallback = null
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val first = purchases?.firstOrNull()
                if (first == null) {
                    callback?.invoke(PlayBillingOutcome.Error("Compra concluída sem comprovante retornado."))
                    return@PurchasesUpdatedListener
                }
                if (first.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    if (!first.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(first.purchaseToken)
                            .build()
                        client.acknowledgePurchase(ackParams) { /* handled server-side as well */ }
                    }
                    val productId = first.products.firstOrNull().orEmpty()
                    callback?.invoke(
                        PlayBillingOutcome.Purchased(
                            productId = productId,
                            purchaseToken = first.purchaseToken,
                            orderId = first.orderId
                        )
                    )
                } else if (first.purchaseState == Purchase.PurchaseState.PENDING) {
                    callback?.invoke(
                        PlayBillingOutcome.Pending("Pagamento pendente no Google Play. Assim que compensar, o acesso será liberado.")
                    )
                } else {
                    callback?.invoke(PlayBillingOutcome.Error("Estado da compra Google Play inválido."))
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                callback?.invoke(PlayBillingOutcome.Cancelled)
            }
            else -> {
                callback?.invoke(
                    PlayBillingOutcome.Error(
                        billingResult.debugMessage.ifBlank {
                            "Google Play Billing indisponível (código ${billingResult.responseCode})."
                        }
                    )
                )
            }
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    suspend fun ensureConnected(): Result<Unit> = suspendCancellableCoroutine { cont ->
        if (client.isReady) {
            cont.resume(Result.success(Unit))
            return@suspendCancellableCoroutine
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (!cont.isActive) return
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    cont.resume(Result.success(Unit))
                } else {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(
                                result.debugMessage.ifBlank {
                                    "Google Play Billing não disponível neste dispositivo (${result.responseCode})."
                                }
                            )
                        )
                    )
                }
            }

            override fun onBillingServiceDisconnected() {
                if (cont.isActive) {
                    cont.resume(Result.failure(IllegalStateException("Serviço Google Play Billing desconectado.")))
                }
            }
        })
    }

    suspend fun queryProductDetails(productId: String, isSubscription: Boolean): Result<ProductDetails> {
        val cleanId = productId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("ID do produto Google Play não configurado para este item."))
        }
        val conn = ensureConnected()
        if (conn.isFailure) return Result.failure(conn.exceptionOrNull()!!)

        val productType = if (isSubscription) BillingClient.ProductType.SUBS else BillingClient.ProductType.INAPP
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(cleanId)
                        .setProductType(productType)
                        .build()
                )
            )
            .build()

        return suspendCancellableCoroutine { cont ->
            client.queryProductDetailsAsync(params) { result, detailsList ->
                if (!cont.isActive) return@queryProductDetailsAsync
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    cont.resume(
                        Result.failure(
                            IllegalStateException(result.debugMessage.ifBlank { "Erro ao consultar produto no Google Play." })
                        )
                    )
                    return@queryProductDetailsAsync
                }
                val match = detailsList.firstOrNull()
                if (match == null) {
                    cont.resume(
                        Result.failure(
                            NoSuchElementException("Produto '$cleanId' não cadastrado ou inativo no Google Play Console.")
                        )
                    )
                } else {
                    cont.resume(Result.success(match))
                }
            }
        }
    }

    suspend fun launchPurchase(
        activity: Activity,
        productId: String,
        isSubscription: Boolean,
        onOutcome: (PlayBillingOutcome) -> Unit
    ) {
        val detailsResult = queryProductDetails(productId, isSubscription)
        val details = detailsResult.getOrNull()
        if (details == null) {
            onOutcome(
                PlayBillingOutcome.Error(
                    detailsResult.exceptionOrNull()?.message ?: "Produto Google Play indisponível."
                )
            )
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                onOutcome(PlayBillingOutcome.Error("Nenhuma oferta de assinatura ativa encontrada no Google Play Console."))
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        pendingCallback = onOutcome
        val launchResult = client.launchBillingFlow(activity, flowParams)
        if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
            pendingCallback = null
            onOutcome(
                PlayBillingOutcome.Error(
                    launchResult.debugMessage.ifBlank { "Falha ao abrir checkout do Google Play." }
                )
            )
        }
    }

    fun release() {
        runCatching { client.endConnection() }
    }
}
