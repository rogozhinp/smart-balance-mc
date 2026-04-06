package com.smartbalance.scenario.model.template;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ScenarioTemplate(
    Long id,
    String type,
    String name,
    String description,
    boolean enabled,
    BigDecimal minBalance,
    String riskLevel,
    LocalDateTime createdAt) {}
