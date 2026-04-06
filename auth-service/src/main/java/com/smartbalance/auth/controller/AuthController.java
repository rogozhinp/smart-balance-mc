package com.smartbalance.auth.controller;

import com.smartbalance.auth.dto.UserInfoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Auth endpoints for JWT-based user info")
@SecurityRequirement(name = "bearerAuth")
public class AuthController {

  @GetMapping("/userinfo")
  @Operation(
      summary = "Get authenticated user info",
      description = "Returns user info from the JWT token: subject, username, email, and roles")
  @ApiResponse(responseCode = "200", description = "User info retrieved successfully")
  @ApiResponse(responseCode = "401", description = "Unauthorized — missing or invalid JWT")
  public Mono<UserInfoResponse> getUserInfo(@AuthenticationPrincipal Jwt jwt) {
    String sub = jwt.getSubject();
    String preferredUsername = jwt.getClaimAsString("preferred_username");
    String email = jwt.getClaimAsString("email");
    List<String> roles = extractRoles(jwt);

    return Mono.just(new UserInfoResponse(sub, preferredUsername, email, roles));
  }

  @SuppressWarnings("unchecked")
  private List<String> extractRoles(Jwt jwt) {
    Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
    if (realmAccess == null) {
      return Collections.emptyList();
    }
    Object rolesObj = realmAccess.get("roles");
    if (rolesObj instanceof List<?> roles) {
      return roles.stream().filter(String.class::isInstance).map(r -> (String) r).toList();
    }
    return Collections.emptyList();
  }
}
