package com.smartbalance.scenario.model.template;

import java.time.LocalDateTime;

public record CalculationConfig(
    Long id, Long templateId, String paramName, String paramValue, LocalDateTime updatedAt) {}
