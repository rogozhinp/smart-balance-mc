package com.smartbalance.scenario.client;

import com.smartbalance.scenario.model.*;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
public class ClientDataServiceClient {

  private static final Logger log = LoggerFactory.getLogger(ClientDataServiceClient.class);

  private final RestTemplate restTemplate;
  private final RetryTemplate retryTemplate;

  public ClientDataServiceClient(RestTemplate clientDataRestTemplate) {
    this.restTemplate = clientDataRestTemplate;
    this.retryTemplate =
        RetryTemplate.builder()
            .maxAttempts(3)
            .exponentialBackoff(1000, 2.0, 10000)
            .retryOn(RestClientException.class)
            .build();
  }

  public ClientFinancialData fetchClientData(Long clientId) {
    log.info("Fetching financial data for client {}", clientId);

    var client =
        retryTemplate.execute(
            ctx -> {
              log.debug(
                  "Fetching client profile {} (attempt {})", clientId, ctx.getRetryCount() + 1);
              return restTemplate.getForObject("/clients/{id}", ClientProfile.class, clientId);
            });

    var accounts =
        retryTemplate.execute(
            ctx -> {
              var response =
                  restTemplate.exchange(
                      "/clients/{id}/accounts",
                      HttpMethod.GET,
                      null,
                      new ParameterizedTypeReference<List<Account>>() {},
                      clientId);
              return response.getBody();
            });

    var transactionPage =
        retryTemplate.execute(
            ctx ->
                restTemplate.getForObject(
                    "/clients/{id}/transactions?page=0&size=100", TransactionPage.class, clientId));

    var transactions = transactionPage != null ? transactionPage.content() : List.<Transaction>of();

    log.info(
        "Fetched data for client {}: {} accounts, {} transactions",
        clientId,
        accounts != null ? accounts.size() : 0,
        transactions.size());

    return new ClientFinancialData(client, accounts, transactions);
  }
}
