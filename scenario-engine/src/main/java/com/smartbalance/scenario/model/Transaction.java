package com.smartbalance.scenario.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Transaction(
    Long id,
    Long clientId,
    Long accountId,
    BigDecimal amount,
    String type,
    String category,
    String description,
    LocalDateTime timestamp) {}
