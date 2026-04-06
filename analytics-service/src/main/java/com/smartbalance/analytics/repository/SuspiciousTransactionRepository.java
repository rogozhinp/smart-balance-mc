package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.SuspiciousTransaction;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SuspiciousTransactionRepository {

  private static final String SUSPICIOUS_SQL =
      """
      WITH account_stats AS (
          SELECT client_id,
                 AVG(ABS(amount)) AS avg_amount,
                 STDDEV(ABS(amount)) AS stddev_amount
          FROM transactions
          GROUP BY client_id
          HAVING COUNT(*) >= 2
      ),
      with_flags AS (
          SELECT t.id AS transaction_id,
                 t.client_id,
                 t.amount,
                 s.avg_amount,
                 COALESCE(s.stddev_amount, 0) AS stddev_amount,
                 CASE
                     WHEN s.stddev_amount > 0
                       THEN ROUND(((ABS(t.amount) - s.avg_amount) / s.stddev_amount)::numeric, 2)
                     ELSE 0
                 END AS deviation_factor,
                 COUNT(*) OVER (
                     PARTITION BY t.client_id
                     ORDER BY t.timestamp
                     RANGE BETWEEN INTERVAL '1 hour' PRECEDING AND CURRENT ROW
                 ) AS tx_count_1h,
                 EXTRACT(HOUR FROM t.timestamp) AS tx_hour
          FROM transactions t
          JOIN account_stats s ON s.client_id = t.client_id
      )
      SELECT transaction_id, client_id, amount, avg_amount, stddev_amount, deviation_factor
      FROM with_flags
      WHERE deviation_factor > ?
         OR tx_count_1h > 3
         OR (tx_hour >= 22 OR tx_hour <= 4) AND ABS(amount) % 1000 = 0
      ORDER BY deviation_factor DESC
      """;

  private final JdbcTemplate jdbc;

  public SuspiciousTransactionRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql() {
    return SUSPICIOUS_SQL;
  }

  public List<SuspiciousTransaction> findSuspicious(double stddevThreshold) {
    return jdbc.query(SUSPICIOUS_SQL, SuspiciousTransactionRepository::mapRow, stddevThreshold);
  }

  public String explain(String sql, Object... args) {
    String explainSql = "EXPLAIN (FORMAT YAML) " + sql;
    return jdbc.queryForObject(explainSql, String.class, args);
  }

  private static SuspiciousTransaction mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new SuspiciousTransaction(
        rs.getLong("transaction_id"),
        rs.getLong("client_id"),
        rs.getBigDecimal("amount").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("avg_amount").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("stddev_amount").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("deviation_factor").setScale(2, RoundingMode.HALF_UP));
  }
}
