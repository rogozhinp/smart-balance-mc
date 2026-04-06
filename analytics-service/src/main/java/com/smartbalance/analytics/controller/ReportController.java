package com.smartbalance.analytics.controller;

import com.smartbalance.analytics.model.AccountTurnover;
import com.smartbalance.analytics.model.BalancePoint;
import com.smartbalance.analytics.model.BranchSummary;
import com.smartbalance.analytics.model.CohortRow;
import com.smartbalance.analytics.model.CompareRequest;
import com.smartbalance.analytics.model.CompareResult;
import com.smartbalance.analytics.model.ExplainRequest;
import com.smartbalance.analytics.model.ExplainResult;
import com.smartbalance.analytics.model.InactiveClient;
import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.SuspiciousTransaction;
import com.smartbalance.analytics.model.TopClient;
import com.smartbalance.analytics.model.TransactionTrend;
import com.smartbalance.analytics.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reports")
@Tag(name = "reports", description = "Analytics report endpoints")
public class ReportController {

  private final ReportService reportService;

  public ReportController(ReportService reportService) {
    this.reportService = reportService;
  }

  @GetMapping("/branch-summary")
  @Operation(
      summary = "Summary by branch (CTE per metric, joined on branch_id)",
      operationId = "getBranchSummary")
  @ApiResponse(responseCode = "200", description = "Branch summary report")
  public ReportResponse<BranchSummary> getBranchSummary(
      @Parameter(description = "Minimum number of clients per branch")
          @RequestParam(required = false)
          Integer minClients) {
    return reportService.getBranchSummary(minClients);
  }

  @GetMapping("/inactive-clients")
  @Operation(
      summary = "Clients with no transactions for N days (NOT EXISTS)",
      operationId = "getInactiveClients")
  @ApiResponse(responseCode = "200", description = "Inactive clients report")
  public ReportResponse<InactiveClient> getInactiveClients(
      @Parameter(description = "Number of days of inactivity") @RequestParam(defaultValue = "90")
          int days) {
    return reportService.getInactiveClients(days);
  }

  @GetMapping("/account-turnover")
  @Operation(summary = "Turnover by account (SUM FILTER + CTE)", operationId = "getAccountTurnover")
  @ApiResponse(responseCode = "200", description = "Account turnover report")
  public ReportResponse<AccountTurnover> getAccountTurnover(
      @Parameter(description = "Month in YYYY-MM format") @RequestParam String month) {
    return reportService.getAccountTurnover(month);
  }

  @GetMapping("/top-clients")
  @Operation(
      summary = "Top-N clients per branch by turnover (ROW_NUMBER window function)",
      operationId = "getTopClients")
  @ApiResponse(responseCode = "200", description = "Top clients report")
  public ReportResponse<TopClient> getTopClients(
      @Parameter(description = "Filter by branch ID")
          @RequestParam(name = "branch_id", required = false)
          Long branchId,
      @Parameter(description = "Top N per branch")
          @RequestParam(required = false, defaultValue = "3")
          Integer limit) {
    return reportService.getTopClients(branchId, limit);
  }

  @GetMapping("/monthly-cohorts")
  @Operation(
      summary = "Monthly cohort retention (CTE pipeline with COUNT DISTINCT FILTER)",
      operationId = "getMonthlyCohorts")
  @ApiResponse(responseCode = "200", description = "Cohort retention report")
  public ReportResponse<CohortRow> getMonthlyCohorts(
      @Parameter(description = "Start month (YYYY-MM)") @RequestParam(defaultValue = "2023-01")
          String from,
      @Parameter(description = "End month (YYYY-MM)") @RequestParam(defaultValue = "2099-12")
          String to) {
    return reportService.getMonthlyCohorts(from, to);
  }

  @GetMapping("/transaction-trends")
  @Operation(
      summary = "Sliding average for transactions (SUM OVER, AVG OVER)",
      operationId = "getTransactionTrends")
  @ApiResponse(responseCode = "200", description = "Transaction trends report")
  public ReportResponse<TransactionTrend> getTransactionTrends(
      @Parameter(description = "Account ID") @RequestParam Long accountId,
      @Parameter(description = "Window size in days")
          @RequestParam(required = false, defaultValue = "30")
          Integer windowDays) {
    return reportService.getTransactionTrends(accountId, windowDays);
  }

  @GetMapping("/suspicious-transactions")
  @Operation(
      summary = "Anomaly detection (STDDEV, COUNT OVER, CTE pipeline)",
      operationId = "getSuspiciousTransactions")
  @ApiResponse(responseCode = "200", description = "Suspicious transactions report")
  public ReportResponse<SuspiciousTransaction> getSuspiciousTransactions(
      @Parameter(description = "Standard deviation threshold")
          @RequestParam(required = false, defaultValue = "3.0")
          Double stddevThreshold) {
    return reportService.getSuspiciousTransactions(stddevThreshold);
  }

  @GetMapping("/balance-history")
  @Operation(
      summary = "Monthly balance history (generate_series + running total)",
      operationId = "getBalanceHistory")
  @ApiResponse(responseCode = "200", description = "Balance history report")
  public ReportResponse<BalancePoint> getBalanceHistory(
      @Parameter(description = "Account ID") @RequestParam(name = "account_id") Long accountId,
      @Parameter(description = "Year") @RequestParam(defaultValue = "2026") Integer year) {
    return reportService.getBalanceHistory(accountId, year);
  }

  @PostMapping("/explain")
  @Operation(summary = "Run EXPLAIN ANALYZE on a custom SQL query", operationId = "explain")
  @ApiResponse(responseCode = "200", description = "EXPLAIN result")
  public ExplainResult explain(@RequestBody ExplainRequest request) {
    return reportService.explain(request.sql());
  }

  @PostMapping("/compare")
  @Operation(
      summary = "Compare EXPLAIN plans for multiple queries side-by-side",
      operationId = "compare")
  @ApiResponse(responseCode = "200", description = "Comparison result")
  public CompareResult compare(@RequestBody CompareRequest request) {
    return reportService.compare(request.queries());
  }
}
