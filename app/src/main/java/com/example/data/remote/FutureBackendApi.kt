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
    val couponCode: String? = null,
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
data class BackendValidateCouponRequest(
    val couponCode: String,
    val subtotalCents: Long
)

@JsonClass(generateAdapter = true)
data class BackendValidateCouponResponse(
    val ok: Boolean = false,
    val code: String? = null,
    val discountPercent: Long = 0L,
    val discountCents: Long = 0L,
    val finalCents: Long = 0L,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendRefundRequestBody(
    val orderId: String,
    val reason: String
)

@JsonClass(generateAdapter = true)
data class BackendProcessRefundBody(
    val requestId: String,
    val action: String,
    val adminNotes: String
)

@JsonClass(generateAdapter = true)
data class BackendGenericResponse(
    val ok: Boolean = false,
    val requestId: String? = null,
    val orderId: String? = null,
    val status: String? = null,
    val token: String? = null,
    val approvalUrl: String? = null,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendVerifyPlayBillingRequest(
    val productId: String,
    val purchaseToken: String,
    val targetType: String,
    val targetId: String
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

    @POST("validateCoupon")
    suspend fun validateCoupon(
        @Body request: BackendValidateCouponRequest
    ): Response<BackendValidateCouponResponse>

    @POST("requestOrderRefund")
    suspend fun requestOrderRefund(
        @Body request: BackendRefundRequestBody
    ): Response<BackendGenericResponse>

    @POST("processOrderRefund")
    suspend fun processOrderRefund(
        @Body request: BackendProcessRefundBody
    ): Response<BackendGenericResponse>

    @POST("requestParentalConsent")
    suspend fun requestParentalConsent(): Response<BackendGenericResponse>

    @POST("verifyPlayBillingPurchase")
    suspend fun verifyPlayBillingPurchase(
        @Body request: BackendVerifyPlayBillingRequest
    ): Response<BackendGenericResponse>
}
