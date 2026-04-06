package com.smartbalance.datagen;

import com.smartbalance.datagen.client.ClientDataClient;
import com.smartbalance.datagen.config.DataGenProperties;
import com.smartbalance.datagen.generator.DataGenerator;
import com.smartbalance.datagen.model.*;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DataGeneratorErrorTest {

  @Test
  public void run_handlesClientCreationFailure() {
    var mockClient =
        new ClientDataClient("http://unused") {
          @Override
          public Optional<ClientResponse> createClient(ClientRequest request) {
            return Optional.empty();
          }

          @Override
          public Optional<AccountResponse> createAccount(long clientId, AccountRequest request) {
            return Optional.empty();
          }

          @Override
          public boolean createTransaction(long clientId, TransactionRequest request) {
            return false;
          }
        };

    var props = new DataGenProperties("http://unused", 3, 1, 50, 3, 2, null, null, null);
    var generator = new DataGenerator(props, mockClient);
    generator.run();
    // Should complete without exception despite all failures
  }

  @Test
  public void run_handlesAccountCreationFailure() {
    var accountCallCount = new AtomicInteger();
    var mockClient =
        new ClientDataClient("http://unused") {
          @Override
          public Optional<ClientResponse> createClient(ClientRequest request) {
            return Optional.of(new ClientResponse(1L, request.username()));
          }

          @Override
          public Optional<AccountResponse> createAccount(long clientId, AccountRequest request) {
            accountCallCount.incrementAndGet();
            return Optional.empty();
          }

          @Override
          public boolean createTransaction(long clientId, TransactionRequest request) {
            return true;
          }
        };

    var props = new DataGenProperties("http://unused", 2, 1, 50, 2, 2, null, null, null);
    var generator = new DataGenerator(props, mockClient);
    generator.run();
    Assert.assertTrue(accountCallCount.get() > 0, "Should attempt account creation");
  }

  @Test
  public void run_handlesTransactionFailure() {
    var txnAttempts = new AtomicInteger();
    var mockClient =
        new ClientDataClient("http://unused") {
          @Override
          public Optional<ClientResponse> createClient(ClientRequest request) {
            return Optional.of(new ClientResponse(1L, request.username()));
          }

          @Override
          public Optional<AccountResponse> createAccount(long clientId, AccountRequest request) {
            return Optional.of(new AccountResponse(clientId * 10, clientId, request.type()));
          }

          @Override
          public boolean createTransaction(long clientId, TransactionRequest request) {
            txnAttempts.incrementAndGet();
            return false;
          }
        };

    var props = new DataGenProperties("http://unused", 1, 1, 50, 1, 2, null, null, null);
    var generator = new DataGenerator(props, mockClient);
    generator.run();
    Assert.assertTrue(txnAttempts.get() > 0, "Should attempt transactions");
  }

  @Test
  public void run_batchSizeLargerThanClients() {
    var txnCount = new AtomicInteger();
    var mockClient =
        new ClientDataClient("http://unused") {
          @Override
          public Optional<ClientResponse> createClient(ClientRequest request) {
            return Optional.of(new ClientResponse(1L, request.username()));
          }

          @Override
          public Optional<AccountResponse> createAccount(long clientId, AccountRequest request) {
            return Optional.of(new AccountResponse(clientId * 10, clientId, request.type()));
          }

          @Override
          public boolean createTransaction(long clientId, TransactionRequest request) {
            txnCount.incrementAndGet();
            return true;
          }
        };

    var props = new DataGenProperties("http://unused", 2, 1, 100, 2, 2, null, null, null);
    var generator = new DataGenerator(props, mockClient);
    generator.run();
    Assert.assertTrue(txnCount.get() > 0);
  }
}
