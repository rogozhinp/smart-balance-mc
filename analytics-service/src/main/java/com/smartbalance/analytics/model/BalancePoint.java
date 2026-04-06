package com.smartbalance.analytics.model;

import java.math.BigDecimal;

public record BalancePoint(
    String month, BigDecimal endBalance, BigDecimal monthlyIncome, BigDecimal monthlyExpense) {}
