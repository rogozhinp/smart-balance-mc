package com.smartbalance.scenario.model.template;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record TemplateRequest(
    @NotBlank String type,
    @NotBlank String name,
    String description,
    @NotNull BigDecimal minBalance,
    @NotBlank String riskLevel) {}
