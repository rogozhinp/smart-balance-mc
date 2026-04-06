package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record CohortRow(
    String cohortMonth, int totalClients, int retained, BigDecimal retentionRate) {}
