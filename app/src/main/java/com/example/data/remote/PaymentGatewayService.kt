package com.example.data.remote

import com.example.BuildConfig
import com.example.core.AppCheckHelper
import com.example.core.InputSecurity
import com.example.domain.model.BillingCycle
import com.example.domain.model.PaymentMethod
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import okhttp3.CertificatePinner
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class CardCheckoutInput(
    val holderName: String,
    val number: String,
    val expiryMonth: String,
    val expiryYear: String,
    val ccv: String,
    val postalCode: String,
    val addressNumber: String,
    val phone: String
)

sealed interface PaymentGatewayResult {
    data class ChargeCreated(
        val customerId: String,
        val paymentId: String,
        val confirmedImmediately: Boolean,
        val statusLabel: String,
        val orderId: String? = null,
        val persistedByBackend: Boolean = false,
        val pixPayload: String? = null,
        val pixEncodedImage: String? = null,
        val boletoUrl: String? = null,
        val boletoIdentificationField: String? = null,
        val cardLast4: String? = null
    ) : PaymentGatewayResult

    data class NeedsConfiguration(val message: String) : PaymentGatewayResult
    data class Failed(val message: String) : PaymentGatewayResult
}

sealed interface PaymentPollResult {
    data class Status(
        val confirmed: Boolean,
        val rawStatus: String,
        val persistedByBackend: Boolean = false
    ) : PaymentPollResult
    data class Error(val message: String) : PaymentPollResult
}

class PaymentGatewayService {

    private val backendBaseUrl: String = BuildConfig.PAYMENT_BACKEND_URL.trim().let { raw ->
        if (raw.isBlank() || raw == "MY_PAYMENT_BACKEND_URL") ""
        else if (raw.endsWith("/")) raw else "$raw/"
    }

    private val sandboxApiKey: String = BuildConfig.PAYMENT_API_KEY.trim()

    fun isBackendConfigured(): Boolean =
        backendBaseUrl.isNotBlank() && InputSecurity.isSafeHttpsUrl(backendBaseUrl)

    private fun isDebugSandboxAllowed(): Boolean =
        BuildConfig.DEBUG &&
            sandboxApiKey.isNotBlank() &&
            sandboxApiKey != "MY_PAYMENT_API_KEY" &&
            !sandboxApiKey.startsWith("\$aact_prod_")

    fun isConfigured(): Boolean = isBackendConfigured() || isDebugSandboxAllowed()

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val backendApi: FutureBackendApi by lazy {
        require(isBackendConfigured()) {
            "Backend HTTPS seguro não configurado."
        }
        val logging = HttpLoggingInterceptor().apply {
            redactHeader("Authorization")
            redactHeader("X-Firebase-AppCheck")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val idToken = runBlocking {
                    runCatching {
                        Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                    }.getOrNull()
                }
                val appCheckToken = runBlocking {
                    AppCheckHelper.getOptionalToken()
                }
                val builder = chain.request().newBuilder()
                    .addHeader("accept", "application/json")
                    .addHeader("content-type", "application/json")
                if (!idToken.isNullOrBlank()) {
                    builder.addHeader("Authorization", "Bearer $idToken")
                }
                if (!appCheckToken.isNullOrBlank()) {
                    builder.addHeader("X-Firebase-AppCheck", appCheckToken)
                }
                chain.proceed(builder.build())
            }
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl(backendBaseUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(FutureBackendApi::class.java)
    }

    private val directSandboxApi: AsaasPaymentApi by lazy {
        require(isDebugSandboxAllowed()) {
            "Chaves de produção ou execução direta em release não são permitidas no cliente."
        }
        val sandboxUrl = "https://api-sandbox.asaas.com/v3/"
        val logging = HttpLoggingInterceptor().apply {
            redactHeader("access_token")
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
            .certificatePinner(buildAsaasCertificatePinner())
            .followRedirects(false)
            .followSslRedirects(false)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .addHeader("accept", "application/json")
                    .addHeader("content-type", "application/json")
                    .addHeader("access_token", sandboxApiKey)
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logging)
            .build()

        Retrofit.Builder()
            .baseUrl(sandboxUrl)
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AsaasPaymentApi::class.java)
    }

    suspend fun createOrderCharge(
        courseIds: List<String>,
        customerName: String,
        customerEmail: String,
        cpfCnpj: String,
        amountCents: Long,
        description: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput? = null,
        couponCode: String? = null
    ): PaymentGatewayResult {
        val cleanCpf = cpfCnpj.filter { it.isDigit() }
        if (cleanCpf.length != 11 && cleanCpf.length != 14) {
            return PaymentGatewayResult.Failed("Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido para emissão da cobrança.")
        }

        if (isBackendConfigured()) {
            return try {
                val resp = backendApi.createOrderCheckout(
                    BackendOrderCheckoutRequest(
                        courseIds = courseIds,
                        cpfCnpj = cleanCpf,
                        paymentMethod = paymentMethod.name,
                        couponCode = couponCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
                        cardInput = cardInput
                    )
                )
                val body = resp.body()
                if (!resp.isSuccessful || body == null || !body.ok) {
                    val err = body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code())
                    return PaymentGatewayResult.Failed(err)
                }
                PaymentGatewayResult.ChargeCreated(
                    customerId = body.customerId.orEmpty(),
                    paymentId = body.paymentId.orEmpty(),
                    confirmedImmediately = body.confirmedImmediately,
                    statusLabel = body.statusLabel ?: "PENDING",
                    orderId = body.orderId,
                    persistedByBackend = body.persistedByBackend,
                    pixPayload = body.pixPayload,
                    pixEncodedImage = body.pixEncodedImage,
                    boletoUrl = body.boletoUrl,
                    boletoIdentificationField = body.boletoIdentificationField,
                    cardLast4 = body.cardLast4
                )
            } catch (e: Exception) {
                PaymentGatewayResult.Failed("Falha ao comunicar com o servidor seguro: ${e.localizedMessage ?: "Erro de rede"}")
            }
        }

        if (!isDebugSandboxAllowed()) {
            return PaymentGatewayResult.NeedsConfiguration(
                if (sandboxApiKey.startsWith("\$aact_prod_")) {
                    "Por segurança (OWASP MASVS), chaves de produção Asaas devem ficar exclusivamente nas Cloud Functions. Configure PAYMENT_BACKEND_URL no painel Secrets."
                } else {
                    "Configure PAYMENT_BACKEND_URL (Cloud Functions) no painel Secrets para processar pagamentos com segurança."
                }
            )
        }

        return createOrderChargeDirectSandbox(
            customerName = customerName,
            customerEmail = customerEmail,
            cleanCpf = cleanCpf,
            amountCents = amountCents,
            description = description,
            paymentMethod = paymentMethod,
            cardInput = cardInput
        )
    }

    suspend fun createSubscriptionCharge(
        planId: String,
        customerName: String,
        customerEmail: String,
        cpfCnpj: String,
        amountCents: Long,
        cycle: BillingCycle,
        description: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput? = null
    ): PaymentGatewayResult {
        val cleanCpf = cpfCnpj.filter { it.isDigit() }
        if (cleanCpf.length != 11 && cleanCpf.length != 14) {
            return PaymentGatewayResult.Failed("Informe um CPF (11 dígitos) ou CNPJ (14 dígitos) válido.")
        }

        if (isBackendConfigured()) {
            return try {
                val resp = backendApi.createSubscriptionCheckout(
                    BackendSubscriptionCheckoutRequest(
                        planId = planId,
                        cpfCnpj = cleanCpf,
                        paymentMethod = paymentMethod.name,
                        cardInput = cardInput
                    )
                )
                val body = resp.body()
                if (!resp.isSuccessful || body == null || !body.ok) {
                    val err = body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code())
                    return PaymentGatewayResult.Failed(err)
                }
                PaymentGatewayResult.ChargeCreated(
                    customerId = body.customerId.orEmpty(),
                    paymentId = body.paymentId.orEmpty(),
                    confirmedImmediately = body.confirmedImmediately,
                    statusLabel = body.statusLabel ?: "PENDING",
                    orderId = body.orderId,
                    persistedByBackend = body.persistedByBackend,
                    pixPayload = body.pixPayload,
                    pixEncodedImage = body.pixEncodedImage,
                    boletoUrl = body.boletoUrl,
                    boletoIdentificationField = body.boletoIdentificationField,
                    cardLast4 = body.cardLast4
                )
            } catch (e: Exception) {
                PaymentGatewayResult.Failed("Falha ao criar assinatura no servidor: ${e.localizedMessage ?: "Erro de rede"}")
            }
        }

        if (!isDebugSandboxAllowed()) {
            return PaymentGatewayResult.NeedsConfiguration(
                "Configure PAYMENT_BACKEND_URL (Cloud Functions) no painel Secrets para ativar assinaturas com segurança."
            )
        }

        return createSubscriptionChargeDirectSandbox(
            customerName = customerName,
            customerEmail = customerEmail,
            cleanCpf = cleanCpf,
            amountCents = amountCents,
            cycle = cycle,
            description = description,
            paymentMethod = paymentMethod,
            cardInput = cardInput
        )
    }

    suspend fun pollPaymentStatus(orderId: String, paymentId: String): PaymentPollResult {
        if (isBackendConfigured()) {
            return try {
                val resp = backendApi.pollOrderStatus(BackendPollOrderRequest(orderId = orderId))
                val body = resp.body()
                if (!resp.isSuccessful || body == null || !body.ok) {
                    val err = body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code())
                    return PaymentPollResult.Error(err)
                }
                PaymentPollResult.Status(
                    confirmed = body.confirmed,
                    rawStatus = body.rawStatus ?: "PENDING",
                    persistedByBackend = true
                )
            } catch (e: Exception) {
                PaymentPollResult.Error(e.localizedMessage ?: "Falha ao consultar status no servidor.")
            }
        }

        if (!isDebugSandboxAllowed()) {
            return PaymentPollResult.Error("Configure PAYMENT_BACKEND_URL (Cloud Functions) nos Secrets.")
        }

        return try {
            val resp = directSandboxApi.getPaymentStatus(paymentId)
            if (!resp.isSuccessful || resp.body() == null) {
                return PaymentPollResult.Error("Não foi possível consultar o pagamento (${resp.code()}).")
            }
            val status = resp.body()!!.status
            val confirmed = status in listOf("CONFIRMED", "RECEIVED", "RECEIVED_IN_CASH")
            PaymentPollResult.Status(confirmed = confirmed, rawStatus = status, persistedByBackend = false)
        } catch (e: Exception) {
            PaymentPollResult.Error(e.localizedMessage ?: "Falha ao consultar status.")
        }
    }

    suspend fun requestOrderRefundRemote(orderId: String, reason: String): Result<String> {
        if (!isBackendConfigured()) {
            return Result.failure(IllegalStateException("Backend HTTPS não configurado."))
        }
        return runCatching {
            val resp = backendApi.requestOrderRefund(BackendRefundRequestBody(orderId = orderId, reason = reason))
            val body = resp.body()
            if (!resp.isSuccessful || body == null || !body.ok) {
                error(body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code()))
            }
            body.requestId ?: orderId
        }
    }

    suspend fun processOrderRefundRemote(
        requestId: String,
        approve: Boolean,
        adminNotes: String
    ): Result<String> {
        if (!isBackendConfigured()) {
            return Result.failure(IllegalStateException("Backend HTTPS não configurado."))
        }
        return runCatching {
            val resp = backendApi.processOrderRefund(
                BackendProcessRefundBody(
                    requestId = requestId,
                    action = if (approve) "APPROVE" else "REJECT",
                    adminNotes = adminNotes
                )
            )
            val body = resp.body()
            if (!resp.isSuccessful || body == null || !body.ok) {
                error(body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code()))
            }
            body.status ?: if (approve) "APPROVED" else "REJECTED"
        }
    }

    suspend fun requestParentalConsentUrl(): Result<String> {
        if (!isBackendConfigured()) {
            return Result.failure(IllegalStateException("Backend HTTPS não configurado."))
        }
        return runCatching {
            val resp = backendApi.requestParentalConsent()
            val body = resp.body()
            if (!resp.isSuccessful || body == null || !body.ok || body.approvalUrl.isNullOrBlank()) {
                error(body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code()))
            }
            body.approvalUrl
        }
    }

    suspend fun verifyPlayBillingPurchase(
        productId: String,
        purchaseToken: String,
        targetType: String,
        targetId: String
    ): Result<String> {
        if (!isBackendConfigured()) {
            return Result.failure(IllegalStateException("Configure PAYMENT_BACKEND_URL para validar compras Google Play."))
        }
        return runCatching {
            val resp = backendApi.verifyPlayBillingPurchase(
                BackendVerifyPlayBillingRequest(
                    productId = productId,
                    purchaseToken = purchaseToken,
                    targetType = targetType,
                    targetId = targetId
                )
            )
            val body = resp.body()
            if (!resp.isSuccessful || body == null || !body.ok) {
                error(body?.error ?: parseBackendError(resp.errorBody()?.string(), resp.code()))
            }
            body.orderId ?: targetId
        }
    }

    private suspend fun createOrderChargeDirectSandbox(
        customerName: String,
        customerEmail: String,
        cleanCpf: String,
        amountCents: Long,
        description: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput?
    ): PaymentGatewayResult {
        return try {
            val customerId = resolveOrCreateCustomer(customerName, customerEmail, cleanCpf, cardInput?.phone)
            val dueDate = futureDueDateIso(daysAhead = if (paymentMethod == PaymentMethod.BOLETO) 3 else 1)
            val billingType = paymentMethod.name

            val cardDto = if (paymentMethod == PaymentMethod.CREDIT_CARD && cardInput != null) {
                AsaasCreditCardDto(
                    holderName = cardInput.holderName.trim(),
                    number = cardInput.number.filter { it.isDigit() },
                    expiryMonth = cardInput.expiryMonth.trim().padStart(2, '0'),
                    expiryYear = cardInput.expiryYear.trim(),
                    ccv = cardInput.ccv.trim()
                )
            } else null

            val holderInfo = if (paymentMethod == PaymentMethod.CREDIT_CARD && cardInput != null) {
                AsaasCreditCardHolderInfoDto(
                    name = customerName,
                    email = customerEmail,
                    cpfCnpj = cleanCpf,
                    postalCode = cardInput.postalCode.filter { it.isDigit() },
                    addressNumber = cardInput.addressNumber.trim().ifBlank { "S/N" },
                    phone = cardInput.phone.filter { it.isDigit() }
                )
            } else null

            val paymentResp = directSandboxApi.createPayment(
                AsaasPaymentRequest(
                    customer = customerId,
                    billingType = billingType,
                    value = (amountCents / 100.0).coerceAtLeast(5.0),
                    dueDate = dueDate,
                    description = description.take(200),
                    creditCard = cardDto,
                    creditCardHolderInfo = holderInfo
                )
            )
            if (!paymentResp.isSuccessful || paymentResp.body() == null) {
                val errBody = paymentResp.errorBody()?.string()?.take(240) ?: "Erro HTTP ${paymentResp.code()}"
                return PaymentGatewayResult.Failed("Gateway recusou a cobrança: $errBody")
            }

            val payment = paymentResp.body()!!
            var pixPayload: String? = null
            var pixEncoded: String? = null
            val boletoUrl: String? = payment.bankSlipUrl ?: payment.invoiceUrl
            var boletoLine: String? = payment.identificationField

            if (paymentMethod == PaymentMethod.PIX) {
                val qrResp = directSandboxApi.getPixQrCode(payment.id)
                if (qrResp.isSuccessful) {
                    pixPayload = qrResp.body()?.payload
                    pixEncoded = qrResp.body()?.encodedImage
                }
            } else if (paymentMethod == PaymentMethod.BOLETO && boletoLine.isNullOrBlank()) {
                val lineResp = directSandboxApi.getBoletoIdentificationField(payment.id)
                if (lineResp.isSuccessful) {
                    boletoLine = lineResp.body()?.identificationField
                }
            }

            val confirmed = payment.status in listOf("CONFIRMED", "RECEIVED", "RECEIVED_IN_CASH")
            val last4 = cardInput?.number?.filter { it.isDigit() }?.takeLast(4)

            PaymentGatewayResult.ChargeCreated(
                customerId = customerId,
                paymentId = payment.id,
                confirmedImmediately = confirmed,
                statusLabel = payment.status,
                persistedByBackend = false,
                pixPayload = pixPayload,
                pixEncodedImage = pixEncoded,
                boletoUrl = boletoUrl,
                boletoIdentificationField = boletoLine,
                cardLast4 = last4
            )
        } catch (e: Exception) {
            PaymentGatewayResult.Failed("Falha ao comunicar com o gateway de pagamento: ${e.localizedMessage ?: "Erro de rede"}")
        }
    }

    private suspend fun createSubscriptionChargeDirectSandbox(
        customerName: String,
        customerEmail: String,
        cleanCpf: String,
        amountCents: Long,
        cycle: BillingCycle,
        description: String,
        paymentMethod: PaymentMethod,
        cardInput: CardCheckoutInput?
    ): PaymentGatewayResult {
        return try {
            val customerId = resolveOrCreateCustomer(customerName, customerEmail, cleanCpf, cardInput?.phone)
            val asaasCycle = if (cycle == BillingCycle.ANNUAL) "YEARLY" else "MONTHLY"
            val subResp = directSandboxApi.createSubscription(
                AsaasSubscriptionRequest(
                    customer = customerId,
                    billingType = paymentMethod.name,
                    value = (amountCents / 100.0).coerceAtLeast(5.0),
                    nextDueDate = futureDueDateIso(1),
                    cycle = asaasCycle,
                    description = description.take(200),
                    creditCard = if (paymentMethod == PaymentMethod.CREDIT_CARD && cardInput != null) {
                        AsaasCreditCardDto(
                            holderName = cardInput.holderName.trim(),
                            number = cardInput.number.filter { it.isDigit() },
                            expiryMonth = cardInput.expiryMonth.trim().padStart(2, '0'),
                            expiryYear = cardInput.expiryYear.trim(),
                            ccv = cardInput.ccv.trim()
                        )
                    } else null,
                    creditCardHolderInfo = if (paymentMethod == PaymentMethod.CREDIT_CARD && cardInput != null) {
                        AsaasCreditCardHolderInfoDto(
                            name = customerName,
                            email = customerEmail,
                            cpfCnpj = cleanCpf,
                            postalCode = cardInput.postalCode.filter { it.isDigit() },
                            addressNumber = cardInput.addressNumber.trim().ifBlank { "S/N" },
                            phone = cardInput.phone.filter { it.isDigit() }
                        )
                    } else null
                )
            )
            if (!subResp.isSuccessful || subResp.body() == null) {
                val errBody = subResp.errorBody()?.string()?.take(240) ?: "Erro HTTP ${subResp.code()}"
                return PaymentGatewayResult.Failed("Erro ao criar assinatura: $errBody")
            }
            val sub = subResp.body()!!
            val immediate = paymentMethod == PaymentMethod.CREDIT_CARD && sub.status == "ACTIVE"
            PaymentGatewayResult.ChargeCreated(
                customerId = customerId,
                paymentId = sub.id,
                confirmedImmediately = immediate,
                statusLabel = sub.status,
                persistedByBackend = false,
                cardLast4 = cardInput?.number?.filter { it.isDigit() }?.takeLast(4)
            )
        } catch (e: Exception) {
            PaymentGatewayResult.Failed("Falha ao criar assinatura: ${e.localizedMessage ?: "Erro de rede"}")
        }
    }

    private suspend fun resolveOrCreateCustomer(
        name: String,
        email: String,
        cleanCpf: String,
        phone: String?
    ): String {
        val existing = directSandboxApi.findCustomersByEmail(email)
        val foundId = existing.body()?.data?.firstOrNull()?.id
        if (!foundId.isNullOrBlank()) return foundId

        val created = directSandboxApi.createCustomer(
            AsaasCustomerRequest(
                name = name,
                email = email,
                cpfCnpj = cleanCpf,
                mobilePhone = phone?.filter { it.isDigit() }?.takeIf { it.length >= 10 }
            )
        )
        if (!created.isSuccessful || created.body() == null) {
            throw IllegalStateException("Erro ao cadastrar cliente no gateway (${created.code()})")
        }
        return created.body()!!.id
    }

    private fun parseBackendError(rawError: String?, httpCode: Int): String {
        if (!rawError.isNullOrBlank()) {
            val parsed = runCatching {
                moshi.adapter(BackendCheckoutResponse::class.java).fromJson(rawError)
            }.getOrNull()
            parsed?.error?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return "Erro ao processar pagamento ($httpCode)."
    }

    private fun futureDueDateIso(daysAhead: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysAhead)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    companion object {
        internal val ASAAS_SPKI_PINS = listOf(
            // Leaf *.asaas.com
            "sha256/RP/LV1BUZ/hpXww7h0/XD3OSzV7bPLGY22Ofyph0mc4=",
            // Intermediate Amazon RSA 2048 M01
            "sha256/DxH4tt40L+eduF6szpY6TONlxhZhBd+pJ9wbHlQ2fuw=",
            // Root Amazon Root CA 1
            "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI="
        )

        fun buildAsaasCertificatePinner(): CertificatePinner {
            return CertificatePinner.Builder().apply {
                ASAAS_SPKI_PINS.forEach { pin ->
                    add("api.asaas.com", pin)
                    add("api-sandbox.asaas.com", pin)
                }
            }.build()
        }
    }
}
