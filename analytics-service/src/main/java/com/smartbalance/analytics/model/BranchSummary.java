package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record BranchSummary(
    long branchId,
    int clientCount,
    BigDecimal totalBalance,
    BigDecimal avgBalance,
    int transactionCount) {}
