package com.smartbalance.datagen.client;

import com.smartbalance.datagen.model.*;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

public class ClientDataClient {

  private static final Logger log = LoggerFactory.getLogger(ClientDataClient.class);
  private final RestClient restClient;
  private final String tokenUrl;
  private final String clientId;
  private final String clientSecret;
  private String cachedToken;
  private Instant tokenExpiry = Instant.EPOCH;

  public ClientDataClient(String baseUrl) {
    this(baseUrl, null, null, null);
  }

  public ClientDataClient(String baseUrl, String tokenUrl, String clientId, String clientSecret) {
    this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    this.tokenUrl = tokenUrl;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
  }

  public Optional<ClientResponse> createClient(ClientRequest request) {
    try {
      return Optional.ofNullable(
          restClient
              .post()
              .uri("/clients")
              .contentType(MediaType.APPLICATION_JSON)
              .headers(h -> addAuth(h))
              .body(request)
              .retrieve()
              .body(ClientResponse.class));
    } catch (Exception e) {
      log.warn("Failed to create client {}: {}", request.username(), e.getMessage());
      return Optional.empty();
    }
  }

  public Optional<AccountResponse> createAccount(long cid, AccountRequest request) {
    try {
      return Optional.ofNullable(
          restClient
              .post()
              .uri("/clients/{clientId}/accounts", cid)
              .contentType(MediaType.APPLICATION_JSON)
              .headers(h -> addAuth(h))
              .body(request)
              .retrieve()
              .body(AccountResponse.class));
    } catch (Exception e) {
      log.warn("Failed to create account for client {}: {}", cid, e.getMessage());
      return Optional.empty();
    }
  }

  public boolean createTransaction(long cid, TransactionRequest request) {
    try {
      restClient
          .post()
          .uri("/clients/{clientId}/transactions", cid)
          .contentType(MediaType.APPLICATION_JSON)
          .headers(h -> addAuth(h))
          .body(request)
          .retrieve()
          .toBodilessEntity();
      return true;
    } catch (Exception e) {
      log.warn(
          "Failed to create transaction for client {}, account {}: {}",
          cid,
          request.accountId(),
          e.getMessage());
      return false;
    }
  }

  private void addAuth(org.springframework.http.HttpHeaders headers) {
    if (tokenUrl == null || tokenUrl.isBlank()) return;
    headers.setBearerAuth(getToken());
  }

  @SuppressWarnings("unchecked")
  private synchronized String getToken() {
    if (cachedToken != null && Instant.now().isBefore(tokenExpiry)) return cachedToken;
    try {
      var tokenClient = RestClient.create(tokenUrl);
      var form =
          "grant_type=client_credentials&client_id=" + clientId + "&client_secret=" + clientSecret;
      var response =
          tokenClient
              .post()
              .contentType(MediaType.APPLICATION_FORM_URLENCODED)
              .body(form)
              .retrieve()
              .body(Map.class);
      cachedToken = (String) response.get("access_token");
      int expiresIn = (Integer) response.get("expires_in");
      tokenExpiry = Instant.now().plusSeconds((long) expiresIn - 10);
      log.info("Obtained service token, expires in {}s", expiresIn);
    } catch (Exception e) {
      log.error("Failed to obtain token: {}", e.getMessage());
      cachedToken = "";
    }
    return cachedToken;
  }
}
