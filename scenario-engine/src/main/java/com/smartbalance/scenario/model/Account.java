package com.smartbalance.scenario.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Account(
    Long id,
    Long clientId,
    String type,
    BigDecimal balance,
    String currency,
    LocalDateTime createdAt) {}
