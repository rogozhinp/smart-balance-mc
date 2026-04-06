package com.smartbalance.scenario.config;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestTemplate;

@Configuration
public class RestClientConfig {

  private static final Logger log = LoggerFactory.getLogger(RestClientConfig.class);

  @Value("${app.keycloak.token-url:}")
  private String tokenUrl;

  @Value("${app.keycloak.client-id:sb-internal}")
  private String clientId;

  @Value("${app.keycloak.client-secret:sb-internal-secret}")
  private String clientSecret;

  @Bean
  public RestTemplate clientDataRestTemplate(
      RestTemplateBuilder builder, @Value("${app.client-data-service.base-url}") String baseUrl) {
    var tmpl =
        builder
            .rootUri(baseUrl)
            .setConnectTimeout(Duration.ofSeconds(5))
            .setReadTimeout(Duration.ofSeconds(10))
            .build();

    if (tokenUrl != null && !tokenUrl.isBlank()) {
      tmpl.getInterceptors().add(new ServiceTokenInterceptor());
    }

    return tmpl;
  }

  private class ServiceTokenInterceptor implements ClientHttpRequestInterceptor {

    private String cachedToken;
    private Instant expiresAt = Instant.EPOCH;

    @Override
    public ClientHttpResponse intercept(
        HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
        throws java.io.IOException {
      request.getHeaders().setBearerAuth(getToken());
      return execution.execute(request, body);
    }

    @SuppressWarnings("unchecked")
    private synchronized String getToken() {
      if (cachedToken != null && Instant.now().isBefore(expiresAt)) {
        return cachedToken;
      }
      try {
        var tokenClient = new RestTemplate();
        var form = new org.springframework.util.LinkedMultiValueMap<String, String>();
        form.add("grant_type", "client_credentials");
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);

        var response = tokenClient.postForObject(tokenUrl, form, Map.class);
        cachedToken = (String) response.get("access_token");
        int expiresIn = (Integer) response.get("expires_in");
        expiresAt = Instant.now().plusSeconds((long) expiresIn - 10);
        log.info("Obtained service token, expires in {}s", expiresIn);
      } catch (Exception e) {
        log.error("Failed to obtain service token: {}", e.getMessage());
        cachedToken = "";
      }
      return cachedToken;
    }
  }
}
