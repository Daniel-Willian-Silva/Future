package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

@JsonClass(generateAdapter = true)
data class BackendOrderCheckoutRequest(
    val courseIds: List<String>,
    val cpfCnpj: String,
    val paymentMethod: String,
    val cardInput: CardCheckoutInput? = null
)

@JsonClass(generateAdapter = true)
data class BackendSubscriptionCheckoutRequest(
    val planId: String,
    val cpfCnpj: String,
    val paymentMethod: String,
    val cardInput: CardCheckoutInput? = null
)

@JsonClass(generateAdapter = true)
data class BackendPollOrderRequest(
    val orderId: String
)

@JsonClass(generateAdapter = true)
data class BackendCheckoutResponse(
    val ok: Boolean = false,
    val orderId: String? = null,
    val persistedByBackend: Boolean = true,
    val customerId: String? = null,
    val paymentId: String? = null,
    val confirmedImmediately: Boolean = false,
    val statusLabel: String? = null,
    val pixPayload: String? = null,
    val pixEncodedImage: String? = null,
    val boletoUrl: String? = null,
    val boletoIdentificationField: String? = null,
    val cardLast4: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendPollResponse(
    val ok: Boolean = false,
    val confirmed: Boolean = false,
    val rawStatus: String? = null,
    val error: String? = null
)

interface FutureBackendApi {
    @POST("createOrderCheckout")
    suspend fun createOrderCheckout(
        @Body request: BackendOrderCheckoutRequest
    ): Response<BackendCheckoutResponse>

    @POST("createSubscriptionCheckout")
    suspend fun createSubscriptionCheckout(
        @Body request: BackendSubscriptionCheckoutRequest
    ): Response<BackendCheckoutResponse>

    @POST("pollOrderStatus")
    suspend fun pollOrderStatus(
        @Body request: BackendPollOrderRequest
    ): Response<BackendPollResponse>
}
