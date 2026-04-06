package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record AccountTurnover(
    long accountId,
    long clientId,
    String accountType,
    BigDecimal totalIncome,
    BigDecimal totalExpense,
    BigDecimal netFlow) {}
