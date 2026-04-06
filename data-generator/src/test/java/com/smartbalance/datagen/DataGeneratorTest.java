package com.smartbalance.datagen;

import com.smartbalance.datagen.client.ClientDataClient;
import com.smartbalance.datagen.config.DataGenProperties;
import com.smartbalance.datagen.generator.DataGenerator;
import com.smartbalance.datagen.model.AccountResponse;
import com.smartbalance.datagen.model.ClientResponse;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.testng.Assert;
import org.testng.annotations.Test;

public class DataGeneratorTest {

  @Test
  public void run_generatesClientsAndTransactions() {
    var txnCount = new AtomicInteger();

    var mockClient =
        new ClientDataClient("http://unused") {
          @Override
          public Optional<ClientResponse> createClient(
              com.smartbalance.datagen.model.ClientRequest request) {
            return Optional.of(
                new ClientResponse(
                    (long) request.username().hashCode() & 0xFFFFL, request.username()));
          }

          @Override
          public Optional<AccountResponse> createAccount(
              long clientId, com.smartbalance.datagen.model.AccountRequest request) {
            return Optional.of(
                new AccountResponse(clientId * 10 + txnCount.get(), clientId, request.type()));
          }

          @Override
          public boolean createTransaction(
              long clientId, com.smartbalance.datagen.model.TransactionRequest request) {
            txnCount.incrementAndGet();
            return true;
          }
        };

    var props = new DataGenProperties("http://unused", 5, 2, 50, 5, 2, null, null, null);
    var generator = new DataGenerator(props, mockClient);

    generator.run();

    Assert.assertTrue(txnCount.get() > 0, "Should generate transactions, got " + txnCount.get());
  }
}
