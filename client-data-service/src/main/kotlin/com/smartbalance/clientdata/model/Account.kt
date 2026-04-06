package com.smartbalance.clientdata.model

import java.math.BigDecimal
import java.time.LocalDateTime

data class Account(
    val id: Long,
    val clientId: Long,
    val type: AccountType,
    val balance: BigDecimal,
    val currency: String,
    val createdAt: LocalDateTime
)

enum class AccountType {
    CHECKING, SAVINGS, CREDIT, DEPOSIT
}
