package com.smartbalance.clientdata.model

import java.math.BigDecimal
import java.time.LocalDateTime

data class Transaction(
    val id: Long,
    val clientId: Long,
    val accountId: Long,
    val amount: BigDecimal,
    val type: TransactionType,
    val category: String?,
    val description: String?,
    val timestamp: LocalDateTime
)

enum class TransactionType {
    INCOME, EXPENSE, TRANSFER
}
