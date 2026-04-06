package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.TransactionTrend;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TransactionTrendsRepository {

  private static final String TRENDS_SQL =
      """
      WITH daily AS (
          SELECT DATE(timestamp) AS dt,
                 SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END) AS daily_total
          FROM transactions
          WHERE account_id = ?
          GROUP BY DATE(timestamp)
      )
      SELECT dt AS date,
             ROUND(daily_total, 2) AS daily_total,
             ROUND(AVG(daily_total) OVER (
                 ORDER BY dt
                 ROWS BETWEEN ? PRECEDING AND CURRENT ROW
             ), 2) AS moving_avg,
             ROUND(SUM(daily_total) OVER (
                 ORDER BY dt
             ), 2) AS cumulative_total
      FROM daily
      ORDER BY dt
      """;

  private final JdbcTemplate jdbc;

  public TransactionTrendsRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql() {
    return TRENDS_SQL;
  }

  public List<TransactionTrend> findTrends(long accountId, int windowDays) {
    return jdbc.query(TRENDS_SQL, TransactionTrendsRepository::mapRow, accountId, windowDays);
  }

  public String explain(String sql, Object... args) {
    String explainSql = "EXPLAIN (FORMAT YAML) " + sql;
    return jdbc.queryForObject(explainSql, String.class, args);
  }

  private static TransactionTrend mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new TransactionTrend(
        rs.getDate("date").toLocalDate(),
        rs.getBigDecimal("daily_total").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("moving_avg").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("cumulative_total").setScale(2, RoundingMode.HALF_UP));
  }
}
