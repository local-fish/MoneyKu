package com.example.moneyku.data.remote

import com.example.moneyku.data.remote.dto.AccountDto
import com.example.moneyku.data.remote.dto.AmountRequest
import com.example.moneyku.data.remote.dto.AuthResponse
import com.example.moneyku.data.remote.dto.CategoryDto
import com.example.moneyku.data.remote.dto.CategoryRequest
import com.example.moneyku.data.remote.dto.GroupTransactionDto
import com.example.moneyku.data.remote.dto.GroupTransactionRequest
import com.example.moneyku.data.remote.dto.LoginRequest
import com.example.moneyku.data.remote.dto.NotificationDto
import com.example.moneyku.data.remote.dto.ReadAllResponse
import com.example.moneyku.data.remote.dto.RegisterRequest
import com.example.moneyku.data.remote.dto.SplitDto
import com.example.moneyku.data.remote.dto.SplitStatusRequest
import com.example.moneyku.data.remote.dto.TransactionDto
import com.example.moneyku.data.remote.dto.TransactionPageDto
import com.example.moneyku.data.remote.dto.TransactionRequest
import com.example.moneyku.data.remote.dto.UpdateUserRequest
import com.example.moneyku.data.remote.dto.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MoneyKuApi {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @GET("users/me")
    suspend fun me(): UserDto

    @PATCH("users/me")
    suspend fun updateMe(@Body body: UpdateUserRequest): UserDto

    @GET("account")
    suspend fun account(): AccountDto

    @POST("account/deposit")
    suspend fun deposit(@Body body: AmountRequest): AccountDto

    @GET("categories")
    suspend fun categories(): List<CategoryDto>

    @POST("categories")
    suspend fun createCategory(@Body body: CategoryRequest): CategoryDto

    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Path("id") id: String): Response<Unit>

    @POST("categories/{id}/allocate")
    suspend fun allocate(@Path("id") id: String, @Body body: AmountRequest): CategoryDto

    @POST("categories/{id}/release")
    suspend fun release(@Path("id") id: String, @Body body: AmountRequest): CategoryDto

    @GET("transactions")
    suspend fun transactions(
        @Query("startDate") startDate: String?,
        @Query("endDate") endDate: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int
    ): TransactionPageDto

    @GET("transactions/{id}")
    suspend fun transaction(@Path("id") id: String): TransactionDto

    @POST("transactions")
    suspend fun createTransaction(@Body body: TransactionRequest): TransactionDto

    @PATCH("transactions/{id}")
    suspend fun updateTransaction(@Path("id") id: String, @Body body: TransactionRequest): TransactionDto

    @DELETE("transactions/{id}")
    suspend fun deleteTransaction(@Path("id") id: String): Response<Unit>

    @GET("group-transactions")
    suspend fun groupTransactions(): List<GroupTransactionDto>

    @GET("group-transactions/{id}")
    suspend fun groupTransaction(@Path("id") id: String): GroupTransactionDto

    @POST("group-transactions")
    suspend fun createGroupTransaction(@Body body: GroupTransactionRequest): GroupTransactionDto

    @PATCH("group-transactions/{id}/splits/{splitId}")
    suspend fun updateSplitStatus(
        @Path("id") id: String,
        @Path("splitId") splitId: String,
        @Body body: SplitStatusRequest
    ): SplitDto

    @DELETE("group-transactions/{id}")
    suspend fun deleteGroupTransaction(@Path("id") id: String): Response<Unit>

    @GET("notifications")
    suspend fun notifications(): List<NotificationDto>

    @PATCH("notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String): NotificationDto

    @PATCH("notifications/read-all")
    suspend fun markAllNotificationsRead(): ReadAllResponse

    @DELETE("notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: String): Response<Unit>
}
