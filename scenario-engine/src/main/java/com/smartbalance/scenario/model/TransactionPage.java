package com.smartbalance.scenario.model;

import java.util.List;

public record TransactionPage(
    List<Transaction> content, int page, int size, long totalElements, int totalPages) {}
