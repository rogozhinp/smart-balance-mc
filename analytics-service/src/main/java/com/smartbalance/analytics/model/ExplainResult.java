package com.smartbalance.analytics.model;

public record ExplainResult(String query, String plan, long executionTimeMs) {}
