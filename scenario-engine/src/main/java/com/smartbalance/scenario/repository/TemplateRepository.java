package com.smartbalance.scenario.repository;

import com.smartbalance.scenario.model.template.CalculationConfig;
import com.smartbalance.scenario.model.template.ScenarioTemplate;
import com.smartbalance.scenario.model.template.ScoringWeight;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class TemplateRepository {

  private static final String COL_DESCRIPTION = "description";
  private static final String PARAM_TEMPLATE_ID = "templateId";

  private final NamedParameterJdbcTemplate jdbc;

  private static final RowMapper<ScenarioTemplate> TEMPLATE_MAPPER =
      (rs, i) ->
          new ScenarioTemplate(
              rs.getLong("id"),
              rs.getString("type"),
              rs.getString("name"),
              rs.getString(COL_DESCRIPTION),
              rs.getBoolean("enabled"),
              rs.getBigDecimal("min_balance"),
              rs.getString("risk_level"),
              rs.getTimestamp("created_at").toLocalDateTime());

  private static final RowMapper<ScoringWeight> WEIGHT_MAPPER =
      (rs, i) ->
          new ScoringWeight(
              rs.getLong("id"),
              rs.getLong("template_id"),
              rs.getString("factor"),
              rs.getBigDecimal("weight"),
              rs.getTimestamp("updated_at").toLocalDateTime());

  private static final RowMapper<CalculationConfig> CONFIG_MAPPER =
      (rs, i) ->
          new CalculationConfig(
              rs.getLong("id"),
              rs.getLong("template_id"),
              rs.getString("param_name"),
              rs.getString("param_value"),
              rs.getTimestamp("updated_at").toLocalDateTime());

  public TemplateRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<ScenarioTemplate> findAllEnabled() {
    return jdbc.query(
        "SELECT * FROM scenario_templates WHERE enabled = true ORDER BY id",
        new MapSqlParameterSource(),
        TEMPLATE_MAPPER);
  }

  public Optional<ScenarioTemplate> findById(Long id) {
    var results =
        jdbc.query(
            "SELECT * FROM scenario_templates WHERE id = :id",
            new MapSqlParameterSource("id", id),
            TEMPLATE_MAPPER);
    return results.stream().findFirst();
  }

  public List<ScoringWeight> findWeightsByTemplateId(Long templateId) {
    return jdbc.query(
        "SELECT * FROM scoring_weights WHERE template_id = :templateId ORDER BY id",
        new MapSqlParameterSource(PARAM_TEMPLATE_ID, templateId),
        WEIGHT_MAPPER);
  }

  public List<CalculationConfig> findConfigsByTemplateId(Long templateId) {
    return jdbc.query(
        "SELECT * FROM calculation_configs WHERE template_id = :templateId ORDER BY id",
        new MapSqlParameterSource(PARAM_TEMPLATE_ID, templateId),
        CONFIG_MAPPER);
  }

  public ScenarioTemplate create(
      String type, String name, String description, BigDecimal minBalance, String riskLevel) {
    var params =
        new MapSqlParameterSource()
            .addValue("type", type)
            .addValue("name", name)
            .addValue(COL_DESCRIPTION, description)
            .addValue("minBalance", minBalance)
            .addValue("riskLevel", riskLevel);
    var keyHolder = new GeneratedKeyHolder();
    jdbc.update(
        "INSERT INTO scenario_templates (type, name, description, min_balance, risk_level) VALUES (:type, :name, :description, :minBalance, :riskLevel)",
        params,
        keyHolder,
        new String[] {"id"});
    return findById(keyHolder.getKey().longValue()).orElseThrow();
  }

  public Optional<ScenarioTemplate> update(
      Long id,
      String type,
      String name,
      String description,
      BigDecimal minBalance,
      String riskLevel) {
    var params =
        new MapSqlParameterSource()
            .addValue("id", id)
            .addValue("type", type)
            .addValue("name", name)
            .addValue(COL_DESCRIPTION, description)
            .addValue("minBalance", minBalance)
            .addValue("riskLevel", riskLevel);
    int updated =
        jdbc.update(
            "UPDATE scenario_templates SET type = :type, name = :name, description = :description, min_balance = :minBalance, risk_level = :riskLevel WHERE id = :id",
            params);
    return updated > 0 ? findById(id) : Optional.empty();
  }

  public boolean disable(Long id) {
    return jdbc.update(
            "UPDATE scenario_templates SET enabled = false WHERE id = :id",
            new MapSqlParameterSource("id", id))
        > 0;
  }

  public void replaceWeights(Long templateId, List<ScoringWeight> weights) {
    jdbc.update(
        "DELETE FROM scoring_weights WHERE template_id = :templateId",
        new MapSqlParameterSource(PARAM_TEMPLATE_ID, templateId));
    for (var w : weights) {
      jdbc.update(
          "INSERT INTO scoring_weights (template_id, factor, weight) VALUES (:templateId, :factor, :weight)",
          new MapSqlParameterSource()
              .addValue(PARAM_TEMPLATE_ID, templateId)
              .addValue("factor", w.factor())
              .addValue("weight", w.weight()));
    }
  }

  public void replaceConfigs(Long templateId, List<CalculationConfig> configs) {
    jdbc.update(
        "DELETE FROM calculation_configs WHERE template_id = :templateId",
        new MapSqlParameterSource(PARAM_TEMPLATE_ID, templateId));
    for (var c : configs) {
      jdbc.update(
          "INSERT INTO calculation_configs (template_id, param_name, param_value) VALUES (:templateId, :paramName, :paramValue)",
          new MapSqlParameterSource()
              .addValue(PARAM_TEMPLATE_ID, templateId)
              .addValue("paramName", c.paramName())
              .addValue("paramValue", c.paramValue()));
    }
  }
}
