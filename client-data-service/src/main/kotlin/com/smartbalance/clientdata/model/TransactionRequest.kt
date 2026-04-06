package com.smartbalance.clientdata.model

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal

data class TransactionRequest(
    @field:NotNull(message = "Account ID is required")
    val accountId: Long,

    @field:NotNull(message = "Amount is required")
    @field:Positive(message = "Amount must be positive")
    val amount: BigDecimal,

    @field:NotNull(message = "Transaction type is required")
    val type: TransactionType,

    val category: String? = null,

    val description: String? = null
)
