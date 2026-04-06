package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.AccountTurnover;
import java.math.RoundingMode;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccountTurnoverRepository {

  public static final String TURNOVER_SQL =
      """
      WITH monthly_tx AS (
          SELECT t.account_id,
                 a.client_id,
                 a.type AS account_type,
                 SUM(t.amount) FILTER (WHERE t.type = 'INCOME')   AS total_income,
                 SUM(t.amount) FILTER (WHERE t.type = 'EXPENSE')  AS total_expense
          FROM transactions t
          JOIN accounts a ON a.id = t.account_id
          WHERE t.timestamp >= ?::date
            AND t.timestamp < (?::date + INTERVAL '1 month')
          GROUP BY t.account_id, a.client_id, a.type
      )
      SELECT account_id,
             client_id,
             account_type,
             COALESCE(total_income, 0)  AS total_income,
             COALESCE(total_expense, 0) AS total_expense,
             COALESCE(total_income, 0) - COALESCE(total_expense, 0) AS net_flow
      FROM monthly_tx
      ORDER BY net_flow DESC
      """;

  public static final String CASE_SQL =
      """
      SELECT t.account_id,
             a.client_id,
             a.type AS account_type,
             COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount END), 0) AS total_income,
             COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount END), 0) AS total_expense,
             COALESCE(SUM(CASE WHEN t.type = 'INCOME' THEN t.amount END), 0)
               - COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount END), 0) AS net_flow
      FROM transactions t
      JOIN accounts a ON a.id = t.account_id
      WHERE t.timestamp >= ?::date
        AND t.timestamp < (?::date + INTERVAL '1 month')
      GROUP BY t.account_id, a.client_id, a.type
      ORDER BY net_flow DESC
      """;

  private final JdbcTemplate jdbc;

  public AccountTurnoverRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String getSql() {
    return TURNOVER_SQL;
  }

  public List<AccountTurnover> findAccountTurnover(String month) {
    String monthStart = month + "-01";
    return jdbc.query(TURNOVER_SQL, AccountTurnoverRepository::mapRow, monthStart, monthStart);
  }

  public String explain(String sql, Object... args) {
    return jdbc.queryForObject("EXPLAIN (FORMAT YAML) " + sql, String.class, args);
  }

  private static AccountTurnover mapRow(ResultSet rs, int rowNum) throws SQLException {
    return new AccountTurnover(
        rs.getLong("account_id"),
        rs.getLong("client_id"),
        rs.getString("account_type"),
        rs.getBigDecimal("total_income").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("total_expense").setScale(2, RoundingMode.HALF_UP),
        rs.getBigDecimal("net_flow").setScale(2, RoundingMode.HALF_UP));
  }
}
