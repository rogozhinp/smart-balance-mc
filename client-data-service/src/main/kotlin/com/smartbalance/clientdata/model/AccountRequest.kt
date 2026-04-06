package com.smartbalance.clientdata.model

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern

data class AccountRequest(
    @field:NotNull(message = "Account type is required")
    val type: AccountType,

    @field:Pattern(
        regexp = "^(RUB|USD|EUR)$",
        message = "Currency must be RUB, USD, or EUR"
    )
    val currency: String = "RUB"
)
