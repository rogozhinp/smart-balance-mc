package com.smartbalance.scenario.model.template;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ScoringWeight(
    Long id, Long templateId, String factor, BigDecimal weight, LocalDateTime updatedAt) {}
