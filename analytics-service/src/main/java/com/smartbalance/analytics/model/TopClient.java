package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record TopClient(
    int rank, long clientId, String username, BigDecimal totalTurnover, int accountCount) {}
