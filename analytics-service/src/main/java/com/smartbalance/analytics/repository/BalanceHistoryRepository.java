package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.BalancePoint;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class BalanceHistoryRepository {

  private static final String BALANCE_HISTORY_SQL =
      """
      WITH month_grid AS (
          SELECT TO_CHAR(gs, 'YYYY-MM') AS month
          FROM generate_series(
              DATE_TRUNC('year', ?::date),
              DATE_TRUNC('year', ?::date) + INTERVAL '11 months',
              INTERVAL '1 month'
          ) AS gs
      ),
      monthly_turnover AS (
          SELECT TO_CHAR(t.timestamp, 'YYYY-MM') AS month,
                 COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount ELSE 0 END), 0) AS income,
                 COALESCE(SUM(CASE WHEN t.type IN ('EXPENSE', 'TRANSFER') THEN t.amount ELSE 0 END), 0) AS expense
          FROM transactions t
          WHERE t.account_id = ?
          GROUP BY 1
      )
      SELECT mg.month,
             COALESCE(mt.income, 0) AS monthly_income,
             COALESCE(mt.expense, 0) AS monthly_expense,
             SUM(COALESCE(mt.income, 0) - COALESCE(mt.expense, 0))
                 OVER (ORDER BY mg.month) AS end_balance
      FROM month_grid mg
      LEFT JOIN monthly_turnover mt ON mt.month = mg.month
      ORDER BY mg.month
      """;

  private final JdbcTemplate jdbc;

  public BalanceHistoryRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String buildSql() {
    return BALANCE_HISTORY_SQL;
  }

  public List<BalancePoint> findBalanceHistory(long accountId, int year) {
    String yearStr = year + "-01-01";
    return jdbc.query(
        BALANCE_HISTORY_SQL, BalanceHistoryRepository::mapRow, yearStr, yearStr, accountId);
  }

  public String explain(String sql, Object... args) {
    return jdbc.queryForObject("EXPLAIN (FORMAT YAML) " + sql, String.class, args);
  }

  private static BalancePoint mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new BalancePoint(
        rs.getString("month"),
        rs.getBigDecimal("end_balance").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("monthly_income").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("monthly_expense").setScale(2, RoundingMode.HALF_UP));
  }
}
