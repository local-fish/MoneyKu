package com.example.moneyku.data.remote.dto

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String,
    val phoneNumber: String? = null
)

data class AuthResponse(
    val accessToken: String?,
    val user: UserDto?
)

data class UserDto(
    val userId: String?,
    val username: String?,
    val email: String?,
    val phoneNumber: String?,
    val avatarUrl: String?,
    val createdAt: String?
)

data class UpdateUserRequest(
    val username: String? = null,
    val phoneNumber: String? = null
)

data class AccountDto(
    val accountId: String?,
    val balance: Double?,
    val totalBudget: Double?,
    val categoryCount: Int?,
    val totalBalance: Double?
)

data class AmountRequest(
    val amount: Long
)

data class CategoryDto(
    val categoryId: String?,
    val name: String?,
    val balance: Double?
)

data class CategoryRequest(
    val name: String
)

data class TransactionDto(
    val transactionId: String?,
    val categoryId: String?,
    val category: CategoryDto?,
    val type: String?,
    val amount: Double?,
    val title: String?,
    val note: String?,
    val transactionDate: String?
)

data class TransactionRequest(
    val categoryId: String,
    val type: String,
    val amount: Long,
    val title: String,
    val note: String?,
    val transactionDate: String
)

data class PageMetaDto(
    val page: Int?,
    val limit: Int?,
    val total: Int?,
    val totalPages: Int?
)

data class TransactionPageDto(
    val data: List<TransactionDto>?,
    val meta: PageMetaDto?
)

data class SplitDto(
    val splitTransactionId: String?,
    val name: String?,
    val amount: Double?,
    val status: String?
)

data class GroupTransactionDto(
    val groupTransactionId: String?,
    val categoryId: String?,
    val category: CategoryDto?,
    val totalAmount: Double?,
    val tax: Double?,
    val service: Double?,
    val groupTransactionDate: String?,
    val splits: List<SplitDto>?
)

data class SplitRequest(
    val name: String,
    val amount: Long
)

data class GroupTransactionRequest(
    val categoryId: String,
    val tax: Long,
    val service: Long,
    val groupTransactionDate: String,
    val splits: List<SplitRequest>
)

data class SplitStatusRequest(
    val status: String
)

data class NotificationDto(
    val notificationId: String?,
    val type: String?,
    val title: String?,
    val message: String?,
    val isRead: Boolean?,
    val createdAt: String?
)

data class ReadAllResponse(
    val updated: Int?
)
