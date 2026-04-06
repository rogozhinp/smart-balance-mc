package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record SuspiciousTransaction(
    long transactionId,
    long clientId,
    BigDecimal amount,
    BigDecimal avgAmount,
    BigDecimal stddev,
    BigDecimal deviationFactor) {}
