package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.TopClient;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TopClientRepository {

  private static final String TOP_CLIENTS_SQL =
      """
      WITH client_turnover AS (
          SELECT c.id AS client_id,
                 c.username,
                 c.branch_id,
                 COALESCE(SUM(ABS(t.amount)), 0) AS total_turnover,
                 COUNT(DISTINCT a.id)             AS account_count
          FROM clients c
          LEFT JOIN accounts a ON a.client_id = c.id
          LEFT JOIN transactions t ON t.client_id = c.id
          GROUP BY c.id, c.username, c.branch_id
      ),
      ranked AS (
          SELECT client_id, username, branch_id, total_turnover, account_count,
                 ROW_NUMBER() OVER (PARTITION BY branch_id ORDER BY total_turnover DESC) AS rn
          FROM client_turnover
          WHERE branch_id IS NOT NULL
      )
      SELECT rn AS rank, client_id, username, total_turnover, account_count
      FROM ranked
      """;

  private static final String WHERE_BRANCH = "\nWHERE branch_id = ?";
  private static final String WHERE_LIMIT = "\nWHERE rn <= ?";
  private static final String WHERE_BRANCH_AND_LIMIT = "\nWHERE branch_id = ? AND rn <= ?";
  private static final String ORDER = "\nORDER BY rank, total_turnover DESC";

  private static final String ALTERNATIVE_LATERAL =
      """
      SELECT c.id, c.username, sub.total_turnover, sub.account_count
      FROM (SELECT DISTINCT branch_id FROM clients WHERE branch_id IS NOT NULL) b
      CROSS JOIN LATERAL (
          SELECT c2.id, c2.username,
                 COALESCE(SUM(ABS(t.amount)), 0) AS total_turnover,
                 COUNT(DISTINCT a.id) AS account_count
          FROM clients c2
          LEFT JOIN accounts a ON a.client_id = c2.id
          LEFT JOIN transactions t ON t.client_id = c2.id
          WHERE c2.branch_id = b.branch_id
          GROUP BY c2.id, c2.username
          ORDER BY total_turnover DESC
          LIMIT ?
      ) sub
      JOIN clients c ON c.id = sub.id""";

  private final JdbcTemplate jdbc;

  public TopClientRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql(Long branchId, Integer limit) {
    String base = TOP_CLIENTS_SQL;
    if (branchId != null && limit != null) {
      return base + WHERE_BRANCH_AND_LIMIT + ORDER;
    } else if (branchId != null) {
      return base + WHERE_BRANCH + ORDER;
    } else if (limit != null) {
      return base + WHERE_LIMIT + ORDER;
    }
    return base + ORDER;
  }

  public List<TopClient> findTopClients(Long branchId, Integer limit) {
    String sql = buildSql(branchId, limit);

    if (branchId != null && limit != null) {
      return jdbc.query(sql, TopClientRepository::mapRow, branchId, limit);
    } else if (branchId != null) {
      return jdbc.query(sql, TopClientRepository::mapRow, branchId);
    } else if (limit != null) {
      return jdbc.query(sql, TopClientRepository::mapRow, limit);
    }
    return jdbc.query(sql, TopClientRepository::mapRow);
  }

  public String alternativeSql() {
    return ALTERNATIVE_LATERAL;
  }

  public String explain(String sql, Object... args) {
    return jdbc.queryForObject("EXPLAIN (FORMAT YAML) " + sql, String.class, args);
  }

  private static TopClient mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new TopClient(
        rs.getInt("rank"),
        rs.getLong("client_id"),
        rs.getString("username"),
        rs.getBigDecimal("total_turnover").setScale(2, RoundingMode.HALF_UP),
        rs.getInt("account_count"));
  }
}
