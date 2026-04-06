package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.CohortRow;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CohortRepository {

  private static final String COHORT_SQL =
      """
      WITH cohorts AS (
          SELECT id AS client_id,
                 TO_CHAR(created_at, 'YYYY-MM') AS cohort_month
          FROM clients
      ),
      activity AS (
          SELECT DISTINCT t.client_id,
                 TO_CHAR(t.timestamp, 'YYYY-MM') AS activity_month
          FROM transactions t
      ),
      retention AS (
          SELECT c.cohort_month,
                 COUNT(DISTINCT c.client_id) AS total_clients,
                 COUNT(DISTINCT a.client_id) FILTER (
                     WHERE a.activity_month > c.cohort_month
                 ) AS retained
          FROM cohorts c
          LEFT JOIN activity a ON a.client_id = c.client_id
          GROUP BY c.cohort_month
      )
      SELECT cohort_month,
             total_clients,
             retained,
             CASE WHEN total_clients > 0
                  THEN ROUND(100.0 * retained / total_clients, 2)
                  ELSE 0
             END AS retention_rate
      FROM retention
      WHERE cohort_month >= ? AND cohort_month <= ?
      ORDER BY cohort_month
      """;

  private static final String ALTERNATIVE_LAG =
      """
      WITH monthly AS (
          SELECT TO_CHAR(created_at, 'YYYY-MM') AS cohort_month,
                 COUNT(*) AS total_clients
          FROM clients
          GROUP BY 1
      )
      SELECT cohort_month, total_clients,
             LAG(total_clients) OVER (ORDER BY cohort_month) AS prev_month_clients
      FROM monthly
      ORDER BY cohort_month""";

  private final JdbcTemplate jdbc;

  public CohortRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql() {
    return COHORT_SQL;
  }

  public List<CohortRow> findCohorts(String from, String to) {
    return jdbc.query(COHORT_SQL, CohortRepository::mapRow, from, to);
  }

  public String alternativeSql() {
    return ALTERNATIVE_LAG;
  }

  public String explain(String sql, Object... args) {
    return jdbc.queryForObject("EXPLAIN (FORMAT YAML) " + sql, String.class, args);
  }

  private static CohortRow mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new CohortRow(
        rs.getString("cohort_month"),
        rs.getInt("total_clients"),
        rs.getInt("retained"),
        rs.getBigDecimal("retention_rate").setScale(2, RoundingMode.HALF_UP));
  }
}
