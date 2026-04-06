package com.smartbalance.clientdata.event

import java.time.Instant

data class ClientDataEvent(
    val clientId: Long,
    val eventType: EventType,
    val timestamp: Instant = Instant.now()
)

enum class EventType {
    TRANSACTION_ADDED,
    BALANCE_CHANGED
}
