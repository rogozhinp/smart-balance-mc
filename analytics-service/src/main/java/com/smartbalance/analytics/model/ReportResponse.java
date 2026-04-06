package com.smartbalance.analytics.model;

import java.util.List;

public record ReportResponse<T>(
    List<T> data,
    String query,
    String explain,
    long executionTimeMs,
    List<Alternative> alternatives) {

  public record Alternative(String name, String query, String description) {}
}
