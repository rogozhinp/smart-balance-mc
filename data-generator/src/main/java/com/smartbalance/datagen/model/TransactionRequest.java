package com.smartbalance.datagen.model;

import java.math.BigDecimal;

public record TransactionRequest(
    Long accountId, BigDecimal amount, String type, String category, String description) {}
