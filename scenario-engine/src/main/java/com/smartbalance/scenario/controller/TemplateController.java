package com.smartbalance.scenario.controller;

import com.smartbalance.scenario.model.template.CalculationConfig;
import com.smartbalance.scenario.model.template.ConfigRequest;
import com.smartbalance.scenario.model.template.ScenarioTemplate;
import com.smartbalance.scenario.model.template.ScoringWeight;
import com.smartbalance.scenario.model.template.TemplateRequest;
import com.smartbalance.scenario.model.template.WeightRequest;
import com.smartbalance.scenario.service.TemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/templates")
@Tag(name = "Templates", description = "Scenario templates and scoring weights (MySQL)")
public class TemplateController {

  private final TemplateService templateService;

  public TemplateController(TemplateService templateService) {
    this.templateService = templateService;
  }

  @GetMapping
  @Operation(summary = "List enabled templates")
  public ResponseEntity<List<ScenarioTemplate>> listTemplates() {
    return ResponseEntity.ok(templateService.listEnabled());
  }

  @GetMapping("/{templateId}")
  @Operation(
      summary = "Get template by ID",
      responses = {
        @ApiResponse(responseCode = "200", description = "Template found"),
        @ApiResponse(responseCode = "404", description = "Template not found")
      })
  public ResponseEntity<ScenarioTemplate> getTemplate(
      @Parameter(description = "Template ID") @PathVariable Long templateId) {
    return templateService
        .getById(templateId)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @GetMapping("/{templateId}/weights")
  @Operation(summary = "Get scoring weights for template")
  public ResponseEntity<List<ScoringWeight>> getWeights(
      @Parameter(description = "Template ID") @PathVariable Long templateId) {
    return ResponseEntity.ok(templateService.getWeights(templateId));
  }

  @GetMapping("/{templateId}/configs")
  @Operation(summary = "Get calculation configs for template")
  public ResponseEntity<List<CalculationConfig>> getConfigs(
      @Parameter(description = "Template ID") @PathVariable Long templateId) {
    return ResponseEntity.ok(templateService.getConfigs(templateId));
  }

  @PostMapping
  @Operation(
      summary = "Create new template (ADMIN)",
      responses = {@ApiResponse(responseCode = "201", description = "Template created")})
  public ResponseEntity<ScenarioTemplate> createTemplate(
      @Valid @RequestBody TemplateRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(templateService.create(request));
  }

  @PutMapping("/{templateId}")
  @Operation(
      summary = "Update template (ADMIN)",
      responses = {
        @ApiResponse(responseCode = "200", description = "Template updated"),
        @ApiResponse(responseCode = "404", description = "Template not found")
      })
  public ResponseEntity<ScenarioTemplate> updateTemplate(
      @Parameter(description = "Template ID") @PathVariable Long templateId,
      @Valid @RequestBody TemplateRequest request) {
    return templateService
        .update(templateId, request)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }

  @DeleteMapping("/{templateId}")
  @Operation(
      summary = "Disable template - soft delete (ADMIN)",
      responses = {
        @ApiResponse(responseCode = "204", description = "Template disabled"),
        @ApiResponse(responseCode = "404", description = "Template not found")
      })
  public ResponseEntity<Void> deleteTemplate(
      @Parameter(description = "Template ID") @PathVariable Long templateId) {
    return templateService.disable(templateId)
        ? ResponseEntity.noContent().build()
        : ResponseEntity.notFound().build();
  }

  @PutMapping("/{templateId}/weights")
  @Operation(summary = "Replace scoring weights (ADMIN)")
  public ResponseEntity<List<ScoringWeight>> updateWeights(
      @Parameter(description = "Template ID") @PathVariable Long templateId,
      @Valid @RequestBody List<WeightRequest> weights) {
    return ResponseEntity.ok(templateService.replaceWeights(templateId, weights));
  }

  @PutMapping("/{templateId}/configs")
  @Operation(summary = "Replace calculation configs (ADMIN)")
  public ResponseEntity<List<CalculationConfig>> updateConfigs(
      @Parameter(description = "Template ID") @PathVariable Long templateId,
      @Valid @RequestBody List<ConfigRequest> configs) {
    return ResponseEntity.ok(templateService.replaceConfigs(templateId, configs));
  }
}
