package com.smartbalance.analytics.repository;

import com.smartbalance.analytics.model.ExplainResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ExplainRepository {

  private static final String EXPLAIN_PREFIX = "EXPLAIN (VERBOSE, BUFFERS, FORMAT YAML) ";

  private final JdbcTemplate jdbc;

  public ExplainRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public ExplainResult explain(String userSql) {
    if (userSql == null || userSql.isBlank()) {
      throw new IllegalArgumentException("SQL query must not be empty");
    }
    long start = System.currentTimeMillis();
    String plan = jdbc.queryForObject(EXPLAIN_PREFIX + userSql, String.class);
    long elapsed = System.currentTimeMillis() - start;
    return new ExplainResult(userSql, plan, elapsed);
  }
}
