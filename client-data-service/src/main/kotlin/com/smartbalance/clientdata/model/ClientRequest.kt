package com.smartbalance.clientdata.model

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern

data class ClientRequest(
    @field:NotBlank(message = "Username is required")
    val username: String,

    @field:NotBlank(message = "Email is required")
    @field:Email(message = "Invalid email format")
    val email: String,

    @field:Pattern(
        regexp = "^\\+?[0-9\\-\\s()]{7,20}$",
        message = "Invalid phone format"
    )
    val phone: String? = null,

    val branchId: Long? = null
)
