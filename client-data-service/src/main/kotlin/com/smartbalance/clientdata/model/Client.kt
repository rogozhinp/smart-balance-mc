package com.smartbalance.clientdata.model

import java.time.LocalDateTime

data class Client(
    val id: Long,
    val username: String,
    val email: String,
    val phone: String?,
    val branchId: Long?,
    val createdAt: LocalDateTime
)
