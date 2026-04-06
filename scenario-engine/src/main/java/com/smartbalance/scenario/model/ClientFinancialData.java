package com.smartbalance.scenario.model;

import java.util.List;

public record ClientFinancialData(
    ClientProfile client, List<Account> accounts, List<Transaction> recentTransactions) {}
