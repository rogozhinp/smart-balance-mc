package com.smartbalance.scenario.config;

import com.smartbalance.scenario.security.KeycloakRoleConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

  private static final String ROLE_ADMIN = "ADMIN";
  private static final String TEMPLATES_PATTERN = "/templates/**";

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/webjars/**",
                        "/health")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/scenarios/**")
                    .hasAnyRole("ANALYST", ROLE_ADMIN)
                    .requestMatchers(HttpMethod.GET, TEMPLATES_PATTERN)
                    .hasAnyRole("ANALYST", ROLE_ADMIN)
                    .requestMatchers(HttpMethod.POST, "/templates")
                    .hasRole(ROLE_ADMIN)
                    .requestMatchers(HttpMethod.PUT, TEMPLATES_PATTERN)
                    .hasRole(ROLE_ADMIN)
                    .requestMatchers(HttpMethod.DELETE, TEMPLATES_PATTERN)
                    .hasRole(ROLE_ADMIN)
                    .anyRequest()
                    .authenticated())
        .oauth2ResourceServer(
            oauth2 ->
                oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
    return http.build();
  }

  private JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
    return converter;
  }
}
