package com.smartbalance.analytics.model;

import java.time.LocalDate;

public record InactiveClient(
    long clientId, String username, LocalDate lastTransactionDate, int daysSinceLastTransaction) {}
