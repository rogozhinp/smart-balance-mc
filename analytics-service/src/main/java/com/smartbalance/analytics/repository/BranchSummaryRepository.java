package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.BranchSummary;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BranchSummaryRepository {

  private static final String BRANCH_SUMMARY_SQL =
      """
      WITH client_stats AS (
          SELECT branch_id,
                 COUNT(*) AS client_count
          FROM clients
          WHERE branch_id IS NOT NULL
          GROUP BY branch_id
      ),
      account_stats AS (
          SELECT c.branch_id,
                 COALESCE(SUM(a.balance), 0) AS total_balance,
                 COALESCE(AVG(a.balance), 0) AS avg_balance
          FROM clients c
          JOIN accounts a ON a.client_id = c.id
          WHERE c.branch_id IS NOT NULL
          GROUP BY c.branch_id
      ),
      tx_stats AS (
          SELECT c.branch_id,
                 COUNT(t.id) AS transaction_count
          FROM clients c
          JOIN transactions t ON t.client_id = c.id
          WHERE c.branch_id IS NOT NULL
          GROUP BY c.branch_id
      )
      SELECT cs.branch_id,
             cs.client_count,
             COALESCE(acs.total_balance, 0) AS total_balance,
             COALESCE(acs.avg_balance, 0)   AS avg_balance,
             COALESCE(ts.transaction_count, 0) AS transaction_count
      FROM client_stats cs
      LEFT JOIN account_stats acs ON acs.branch_id = cs.branch_id
      LEFT JOIN tx_stats ts ON ts.branch_id = cs.branch_id
      """;

  private static final String WHERE_MIN_CLIENTS = "\nWHERE cs.client_count >= ?";

  private final JdbcTemplate jdbc;

  public BranchSummaryRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql(Integer minClients) {
    if (minClients != null && minClients > 0) {
      return BRANCH_SUMMARY_SQL + WHERE_MIN_CLIENTS;
    }
    return BRANCH_SUMMARY_SQL;
  }

  public List<BranchSummary> findBranchSummary(Integer minClients) {
    String sql = buildSql(minClients);

    if (minClients != null && minClients > 0) {
      return jdbc.query(sql, BranchSummaryRepository::mapRow, minClients);
    }
    return jdbc.query(sql, BranchSummaryRepository::mapRow);
  }

  public String explain(String sql, Object... args) {
    String explainSql = "EXPLAIN (FORMAT YAML) " + sql;
    return jdbc.queryForObject(explainSql, String.class, args);
  }

  private static BranchSummary mapRow(java.sql.ResultSet rs, int rowNum)
      throws java.sql.SQLException {
    return new BranchSummary(
        rs.getLong("branch_id"),
        rs.getInt("client_count"),
        rs.getBigDecimal("total_balance").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("avg_balance").setScale(2, RoundingMode.HALF_UP),
        rs.getInt("transaction_count"));
  }
}
