package com.smartbalance.analytics.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionTrend(
    LocalDate date, BigDecimal dailyTotal, BigDecimal movingAvg, BigDecimal cumulativeTotal) {}
