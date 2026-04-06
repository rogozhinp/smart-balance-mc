package com.smartbalance.analytics.service;

import com.smartbalance.analytics.model.AccountTurnover;
import com.smartbalance.analytics.model.BalancePoint;
import com.smartbalance.analytics.model.BranchSummary;
import com.smartbalance.analytics.model.CohortRow;
import com.smartbalance.analytics.model.CompareResult;
import com.smartbalance.analytics.model.ExplainResult;
import com.smartbalance.analytics.model.InactiveClient;
import com.smartbalance.analytics.model.ReportResponse;
import com.smartbalance.analytics.model.ReportResponse.Alternative;
import com.smartbalance.analytics.model.SuspiciousTransaction;
import com.smartbalance.analytics.model.TopClient;
import com.smartbalance.analytics.model.TransactionTrend;
import com.smartbalance.analytics.repository.AccountTurnoverRepository;
import com.smartbalance.analytics.repository.BalanceHistoryRepository;
import com.smartbalance.analytics.repository.BranchSummaryRepository;
import com.smartbalance.analytics.repository.CohortRepository;
import com.smartbalance.analytics.repository.ExplainRepository;
import com.smartbalance.analytics.repository.InactiveClientRepository;
import com.smartbalance.analytics.repository.SuspiciousTransactionRepository;
import com.smartbalance.analytics.repository.TopClientRepository;
import com.smartbalance.analytics.repository.TransactionTrendsRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReportServiceImpl implements ReportService {

  private static final Logger log = LoggerFactory.getLogger(ReportServiceImpl.class);

  private final BranchSummaryRepository branchSummaryRepository;
  private final InactiveClientRepository inactiveClientRepository;
  private final AccountTurnoverRepository accountTurnoverRepository;
  private final TopClientRepository topClientRepository;
  private final CohortRepository cohortRepository;
  private final TransactionTrendsRepository trendsRepository;
  private final SuspiciousTransactionRepository suspiciousRepository;
  private final BalanceHistoryRepository balanceHistoryRepository;
  private final ExplainRepository explainRepository;

  public ReportServiceImpl(
      BranchSummaryRepository branchSummaryRepository,
      InactiveClientRepository inactiveClientRepository,
      AccountTurnoverRepository accountTurnoverRepository,
      TopClientRepository topClientRepository,
      CohortRepository cohortRepository,
      TransactionTrendsRepository trendsRepository,
      SuspiciousTransactionRepository suspiciousRepository,
      BalanceHistoryRepository balanceHistoryRepository,
      ExplainRepository explainRepository) {
    this.branchSummaryRepository = branchSummaryRepository;
    this.inactiveClientRepository = inactiveClientRepository;
    this.accountTurnoverRepository = accountTurnoverRepository;
    this.topClientRepository = topClientRepository;
    this.cohortRepository = cohortRepository;
    this.trendsRepository = trendsRepository;
    this.suspiciousRepository = suspiciousRepository;
    this.balanceHistoryRepository = balanceHistoryRepository;
    this.explainRepository = explainRepository;
  }

  @Override
  public ReportResponse<BranchSummary> getBranchSummary(Integer minClients) {
    log.info("Generating branch-summary report, minClients={}", minClients);

    String sql = branchSummaryRepository.buildSql(minClients);

    long start = System.currentTimeMillis();
    List<BranchSummary> data = branchSummaryRepository.findBranchSummary(minClients);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput =
        minClients != null && minClients > 0
            ? safeExplain(branchSummaryRepository::explain, sql, minClients)
            : safeExplain(branchSummaryRepository::explain, sql);

    log.info("Branch-summary report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "Naive multi-JOIN",
                "SELECT c.branch_id, COUNT(DISTINCT c.id), SUM(a.balance), AVG(a.balance),"
                    + " COUNT(t.id) FROM clients c LEFT JOIN accounts a ON a.client_id = c.id LEFT"
                    + " JOIN transactions t ON t.client_id = c.id GROUP BY c.branch_id",
                "Simple approach but causes row explosion when clients have multiple accounts and"
                    + " transactions, inflating COUNT and SUM values"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<InactiveClient> getInactiveClients(int days) {
    log.info("Generating inactive-clients report, days={}", days);

    String sql = inactiveClientRepository.getSql();

    long start = System.currentTimeMillis();
    List<InactiveClient> data = inactiveClientRepository.findInactiveClients(days);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput = safeExplain(inactiveClientRepository::explain, sql, days);

    log.info("Inactive-clients report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "LEFT JOIN IS NULL",
                InactiveClientRepository.LEFT_JOIN_SQL,
                "Uses LEFT JOIN with IS NULL check — often similar performance to NOT EXISTS"),
            new Alternative(
                "NOT IN subquery",
                InactiveClientRepository.NOT_IN_SQL,
                "NOT IN approach — can be slower with NULLs and large datasets"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<AccountTurnover> getAccountTurnover(String month) {
    log.info("Generating account-turnover report, month={}", month);

    String sql = accountTurnoverRepository.getSql();
    String monthStart = month + "-01";

    long start = System.currentTimeMillis();
    List<AccountTurnover> data = accountTurnoverRepository.findAccountTurnover(month);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput =
        safeExplain(accountTurnoverRepository::explain, sql, monthStart, monthStart);

    log.info("Account-turnover report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "CASE-based aggregation",
                AccountTurnoverRepository.CASE_SQL,
                "Uses CASE WHEN instead of FILTER — portable across databases but less readable"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<TopClient> getTopClients(Long branchId, Integer limit) {
    log.info("Generating top-clients report, branchId={}, limit={}", branchId, limit);

    String sql = topClientRepository.buildSql(branchId, limit);

    long start = System.currentTimeMillis();
    List<TopClient> data = topClientRepository.findTopClients(branchId, limit);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput = safeExplainTopClients(sql, branchId, limit);

    log.info("Top-clients report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "LATERAL JOIN + LIMIT",
                topClientRepository.alternativeSql(),
                "Uses LATERAL subquery to pick top-N per branch without window functions."
                    + " More efficient when N is small relative to total clients."));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<CohortRow> getMonthlyCohorts(String from, String to) {
    log.info("Generating monthly-cohorts report, from={}, to={}", from, to);

    String sql = cohortRepository.buildSql();

    long start = System.currentTimeMillis();
    List<CohortRow> data = cohortRepository.findCohorts(from, to);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput = safeExplain(cohortRepository::explain, sql, from, to);

    log.info("Monthly-cohorts report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "LAG for month-over-month trend",
                cohortRepository.alternativeSql(),
                "Simpler query using LAG() to compare cohort sizes month-over-month"
                    + " instead of tracking individual client retention."));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<TransactionTrend> getTransactionTrends(Long accountId, Integer windowDays) {
    int window = windowDays != null ? windowDays : 30;
    log.info(
        "Generating transaction-trends report, accountId={}, windowDays={}", accountId, window);

    String sql = trendsRepository.buildSql();

    long start = System.currentTimeMillis();
    List<TransactionTrend> data = trendsRepository.findTrends(accountId, window);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput = safeExplain(trendsRepository::explain, sql, accountId, window);

    log.info("Transaction-trends report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "ROWS-based window frame",
                "SELECT dt, daily_total, AVG(daily_total) OVER (ORDER BY dt ROWS BETWEEN 6"
                    + " PRECEDING AND CURRENT ROW) AS moving_avg FROM daily",
                "Uses fixed row count instead of parameterized window; simpler but less flexible"),
            new Alternative(
                "RANGE-based window frame",
                "SELECT dt, daily_total, AVG(daily_total) OVER (ORDER BY dt RANGE BETWEEN"
                    + " INTERVAL '7 days' PRECEDING AND CURRENT ROW) AS moving_avg FROM daily",
                "Uses time-based range instead of row count; handles gaps in dates correctly but"
                    + " requires date-typed ORDER BY"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<SuspiciousTransaction> getSuspiciousTransactions(Double stddevThreshold) {
    double threshold = stddevThreshold != null ? stddevThreshold : 3.0;
    log.info("Generating suspicious-transactions report, stddevThreshold={}", threshold);

    String sql = suspiciousRepository.buildSql();

    long start = System.currentTimeMillis();
    List<SuspiciousTransaction> data = suspiciousRepository.findSuspicious(threshold);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput = safeExplain(suspiciousRepository::explain, sql, threshold);

    log.info("Suspicious-transactions report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "Subquery-based approach",
                "SELECT t.* FROM transactions t WHERE ABS(t.amount) > (SELECT AVG(ABS(amount)) *"
                    + " 5 FROM transactions t2 WHERE t2.client_id = t.client_id)",
                "Simpler correlated subquery but runs per-row; slower on large datasets"),
            new Alternative(
                "Materialized stats table",
                "CREATE MATERIALIZED VIEW client_stats AS SELECT client_id, AVG(...), STDDEV(...)"
                    + " FROM transactions GROUP BY client_id; SELECT ... FROM transactions JOIN"
                    + " client_stats ...",
                "Pre-computed statistics; faster queries but requires periodic refresh"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ReportResponse<BalancePoint> getBalanceHistory(long accountId, int year) {
    log.info("Generating balance-history report, accountId={}, year={}", accountId, year);

    String sql = balanceHistoryRepository.buildSql();
    String yearStr = year + "-01-01";

    long start = System.currentTimeMillis();
    List<BalancePoint> data = balanceHistoryRepository.findBalanceHistory(accountId, year);
    long elapsed = System.currentTimeMillis() - start;

    String explainOutput =
        safeExplain(balanceHistoryRepository::explain, sql, yearStr, yearStr, accountId);

    log.info("Balance-history report: {} rows in {} ms", data.size(), elapsed);

    List<Alternative> alternatives =
        List.of(
            new Alternative(
                "Recursive CTE running total",
                "WITH RECURSIVE running AS (...) SELECT month, balance FROM running",
                "Uses recursive CTE instead of SUM() OVER window; more portable but slower"));

    return new ReportResponse<>(data, sql, explainOutput, elapsed, alternatives);
  }

  @Override
  public ExplainResult explain(String sql) {
    log.info("Running EXPLAIN for custom query");
    return explainRepository.explain(sql);
  }

  @Override
  public CompareResult compare(List<String> queries) {
    log.info("Comparing {} queries", queries.size());
    List<ExplainResult> results = queries.stream().map(explainRepository::explain).toList();
    return new CompareResult(results);
  }

  @FunctionalInterface
  private interface ExplainFunction {
    String explain(String sql, Object... args);
  }

  private static final String EXPLAIN_WARN = "EXPLAIN failed: {}";
  private static final String EXPLAIN_UNAVAILABLE = "EXPLAIN unavailable: ";

  private String safeExplain(ExplainFunction fn, String sql, Object... args) {
    try {
      return fn.explain(sql, args);
    } catch (Exception e) {
      log.warn(EXPLAIN_WARN, e.getMessage());
      return EXPLAIN_UNAVAILABLE + e.getMessage();
    }
  }

  private String safeExplainTopClients(String sql, Long branchId, Integer limit) {
    try {
      if (branchId != null && limit != null) {
        return topClientRepository.explain(sql, branchId, limit);
      } else if (branchId != null) {
        return topClientRepository.explain(sql, branchId);
      } else if (limit != null) {
        return topClientRepository.explain(sql, limit);
      }
      return topClientRepository.explain(sql);
    } catch (Exception e) {
      log.warn(EXPLAIN_WARN, e.getMessage());
      return EXPLAIN_UNAVAILABLE + e.getMessage();
    }
  }
}
