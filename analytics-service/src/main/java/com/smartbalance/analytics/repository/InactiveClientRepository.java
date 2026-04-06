package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.InactiveClient;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class InactiveClientRepository {

  public static final String NOT_EXISTS_SQL =
      """
      SELECT c.id AS client_id,
             c.username,
             (SELECT MAX(t.timestamp)::date FROM transactions t WHERE t.client_id = c.id) AS last_tx_date,
             CURRENT_DATE - (SELECT MAX(t.timestamp)::date FROM transactions t WHERE t.client_id = c.id) AS days_since
      FROM clients c
      WHERE NOT EXISTS (
          SELECT 1 FROM transactions t
          WHERE t.client_id = c.id
            AND t.timestamp >= CURRENT_TIMESTAMP - INTERVAL '1 day' * ?
      )
      ORDER BY days_since DESC NULLS FIRST
      """;

  public static final String LEFT_JOIN_SQL =
      """
      SELECT c.id AS client_id,
             c.username,
             MAX(t.timestamp)::date AS last_tx_date,
             CURRENT_DATE - MAX(t.timestamp)::date AS days_since
      FROM clients c
      LEFT JOIN transactions t ON t.client_id = c.id
          AND t.timestamp >= CURRENT_TIMESTAMP - INTERVAL '1 day' * ?
      WHERE t.id IS NULL
      GROUP BY c.id, c.username
      ORDER BY days_since DESC NULLS FIRST
      """;

  public static final String NOT_IN_SQL =
      """
      SELECT c.id AS client_id,
             c.username,
             (SELECT MAX(t.timestamp)::date FROM transactions t WHERE t.client_id = c.id) AS last_tx_date,
             CURRENT_DATE - (SELECT MAX(t.timestamp)::date FROM transactions t WHERE t.client_id = c.id) AS days_since
      FROM clients c
      WHERE c.id NOT IN (
          SELECT DISTINCT t.client_id FROM transactions t
          WHERE t.timestamp >= CURRENT_TIMESTAMP - INTERVAL '1 day' * ?
      )
      ORDER BY days_since DESC NULLS FIRST
      """;

  private final JdbcTemplate jdbc;

  public InactiveClientRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String getSql() {
    return NOT_EXISTS_SQL;
  }

  public List<InactiveClient> findInactiveClients(int days) {
    return jdbc.query(NOT_EXISTS_SQL, InactiveClientRepository::mapRow, days);
  }

  public String explain(String sql, Object... args) {
    return jdbc.queryForObject("EXPLAIN (FORMAT YAML) " + sql, String.class, args);
  }

  private static InactiveClient mapRow(ResultSet rs, int rowNum) throws SQLException {
    var lastDate = rs.getDate("last_tx_date");
    return new InactiveClient(
        rs.getLong("client_id"),
        rs.getString("username"),
        lastDate != null ? lastDate.toLocalDate() : null,
        rs.getInt("days_since"));
  }
}
