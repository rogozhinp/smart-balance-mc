package com.smartbalance.scenario.model.template;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record WeightRequest(@NotBlank String factor, @NotNull BigDecimal weight) {}
