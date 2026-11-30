package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AsaasCustomerRequest(
    val name: String,
    val email: String,
    val cpfCnpj: String,
    val mobilePhone: String? = null
)

@JsonClass(generateAdapter = true)
data class AsaasCustomerResponse(
    val id: String,
    val name: String? = null,
    val email: String? = null
)

@JsonClass(generateAdapter = true)
data class AsaasCustomerListResponse(
    val data: List<AsaasCustomerResponse> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AsaasCreditCardDto(
    val holderName: String,
    val number: String,
    val expiryMonth: String,
    val expiryYear: String,
    val ccv: String
)

@JsonClass(generateAdapter = true)
data class AsaasCreditCardHolderInfoDto(
    val name: String,
    val email: String,
    val cpfCnpj: String,
    val postalCode: String,
    val addressNumber: String,
    val phone: String
)

@JsonClass(generateAdapter = true)
data class AsaasPaymentRequest(
    val customer: String,
    val billingType: String, // "PIX", "BOLETO", "CREDIT_CARD"
    val value: Double,
    val dueDate: String,
    val description: String,
    val externalReference: String? = null,
    val creditCard: AsaasCreditCardDto? = null,
    val creditCardHolderInfo: AsaasCreditCardHolderInfoDto? = null
)

@JsonClass(generateAdapter = true)
data class AsaasPaymentResponse(
    val id: String,
    val status: String,
    val billingType: String? = null,
    val value: Double? = null,
    val bankSlipUrl: String? = null,
    val invoiceUrl: String? = null,
    val nossonumero: String? = null,
    val identificationField: String? = null
)

@JsonClass(generateAdapter = true)
data class AsaasIdentificationFieldResponse(
    val identificationField: String? = null,
    val nossoNumero: String? = null,
    val barCode: String? = null
)

@JsonClass(generateAdapter = true)
data class AsaasPixQrCodeResponse(
    val encodedImage: String? = null,
    val payload: String? = null,
    val expirationDate: String? = null
)

@JsonClass(generateAdapter = true)
data class AsaasSubscriptionRequest(
    val customer: String,
    val billingType: String,
    val value: Double,
    val nextDueDate: String,
    val cycle: String, // "MONTHLY", "YEARLY"
    val description: String,
    val creditCard: AsaasCreditCardDto? = null,
    val creditCardHolderInfo: AsaasCreditCardHolderInfoDto? = null
)

@JsonClass(generateAdapter = true)
data class AsaasSubscriptionResponse(
    val id: String,
    val status: String,
    val billingType: String? = null
)

interface AsaasPaymentApi {
    @GET("customers")
    suspend fun findCustomersByEmail(
        @Query("email") email: String
    ): Response<AsaasCustomerListResponse>

    @POST("customers")
    suspend fun createCustomer(
        @Body request: AsaasCustomerRequest
    ): Response<AsaasCustomerResponse>

    @POST("payments")
    suspend fun createPayment(
        @Body request: AsaasPaymentRequest
    ): Response<AsaasPaymentResponse>

    @GET("payments/{id}")
    suspend fun getPaymentStatus(
        @Path("id") paymentId: String
    ): Response<AsaasPaymentResponse>

    @GET("payments/{id}/pixQrCode")
    suspend fun getPixQrCode(
        @Path("id") paymentId: String
    ): Response<AsaasPixQrCodeResponse>

    @GET("payments/{id}/identificationField")
    suspend fun getBoletoIdentificationField(
        @Path("id") paymentId: String
    ): Response<AsaasIdentificationFieldResponse>

    @POST("subscriptions")
    suspend fun createSubscription(
        @Body request: AsaasSubscriptionRequest
    ): Response<AsaasSubscriptionResponse>

    @DELETE("subscriptions/{id}")
    suspend fun cancelSubscription(
        @Path("id") subscriptionId: String
    ): Response<AsaasSubscriptionResponse>
}
