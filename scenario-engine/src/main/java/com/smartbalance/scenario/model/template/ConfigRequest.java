package com.smartbalance.scenario.model.template;

import jakarta.validation.constraints.NotBlank;

public record ConfigRequest(@NotBlank String paramName, @NotBlank String paramValue) {}
