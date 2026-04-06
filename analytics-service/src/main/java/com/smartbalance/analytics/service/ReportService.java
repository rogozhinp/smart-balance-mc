package com.smartbalance.analytics.service;

import com.smartbalance.analytics.model.AccountTurnover;
import com.smartbalance.analytics.model.BalancePoint;
import com.smartbalance.analytics.model.BranchSummary;
import com.smartbalance.analytics.model.CohortRow;
import com.smartbalance.analytics.model.CompareResult;
import com.smartbalance.analytics.model.ExplainResult;
import com.smartbalance.analytics.model.InactiveClient;
import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.SuspiciousTransaction;
import com.smartbalance.analytics.model.TopClient;
import com.smartbalance.analytics.model.TransactionTrend;
import java.util.List;

public interface ReportService {

  ReportResponse<BranchSummary> getBranchSummary(Integer minClients);

  ReportResponse<InactiveClient> getInactiveClients(int days);

  ReportResponse<AccountTurnover> getAccountTurnover(String month);

  ReportResponse<TopClient> getTopClients(Long branchId, Integer limit);

  ReportResponse<CohortRow> getMonthlyCohorts(String from, String to);

  ReportResponse<TransactionTrend> getTransactionTrends(Long accountId, Integer windowDays);

  ReportResponse<SuspiciousTransaction> getSuspiciousTransactions(Double stddevThreshold);

  ReportResponse<BalancePoint> getBalanceHistory(long accountId, int year);

  ExplainResult explain(String sql);

  CompareResult compare(List<String> queries);
}
