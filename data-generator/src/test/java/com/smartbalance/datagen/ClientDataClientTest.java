package com.smartbalance.datagen;

import com.smartbalance.datagen.client.ClientDataClient;
import com.smartbalance.datagen.model.AccountRequest;
import com.smartbalance.datagen.model.ClientRequest;
import com.smartbalance.datagen.model.TransactionRequest;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class ClientDataClientTest {

  private HttpServer tokenServer;
  private int tokenPort;

  @BeforeClass
  public void setUp() throws IOException {
    tokenServer = HttpServer.create(new InetSocketAddress(0), 0);
    tokenPort = tokenServer.getAddress().getPort();

    tokenServer.createContext(
        "/token",
        exchange -> {
          String body = "{\"access_token\":\"test-token\",\"expires_in\":300}";
          exchange.getResponseHeaders().set("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length());
          exchange.getResponseBody().write(body.getBytes());
          exchange.getResponseBody().close();
        });
    tokenServer.start();
  }

  @AfterClass
  public void tearDown() {
    if (tokenServer != null) tokenServer.stop(0);
  }

  @Test
  public void createClient_returnsEmptyOnConnectionError() {
    var client = new ClientDataClient("http://localhost:1");
    var result =
        client.createClient(new ClientRequest("test", "test@test.com", "+71234567890", 1L));
    Assert.assertTrue(result.isEmpty());
  }

  @Test
  public void createAccount_returnsEmptyOnConnectionError() {
    var client = new ClientDataClient("http://localhost:1");
    var result = client.createAccount(1L, new AccountRequest("CHECKING", "RUB"));
    Assert.assertTrue(result.isEmpty());
  }

  @Test
  public void createTransaction_returnsFalseOnConnectionError() {
    var client = new ClientDataClient("http://localhost:1");
    var result =
        client.createTransaction(
            1L, new TransactionRequest(1L, BigDecimal.valueOf(100), "INCOME", "SALARY", "Test"));
    Assert.assertFalse(result);
  }

  @Test
  public void constructor_withNullTokenUrl_createsClient() {
    var client = new ClientDataClient("http://localhost:1", null, null, null);
    Assert.assertNotNull(client);
  }

  @Test
  public void constructor_withBlankTokenUrl_createsClient() {
    var client = new ClientDataClient("http://localhost:1", "", null, null);
    Assert.assertNotNull(client);
  }

  @Test
  public void createClient_withValidToken_obtainsTokenThenFails() {
    var client =
        new ClientDataClient(
            "http://localhost:1",
            "http://localhost:" + tokenPort + "/token",
            "client-id",
            "secret");
    var result =
        client.createClient(new ClientRequest("test", "test@test.com", "+71234567890", 1L));
    Assert.assertTrue(result.isEmpty());
  }

  @Test
  public void createAccount_withValidToken_obtainsTokenThenFails() {
    var client =
        new ClientDataClient(
            "http://localhost:1",
            "http://localhost:" + tokenPort + "/token",
            "client-id",
            "secret");
    var result = client.createAccount(1L, new AccountRequest("CHECKING", "RUB"));
    Assert.assertTrue(result.isEmpty());
  }

  @Test
  public void createTransaction_withValidToken_obtainsTokenThenFails() {
    var client =
        new ClientDataClient(
            "http://localhost:1",
            "http://localhost:" + tokenPort + "/token",
            "client-id",
            "secret");
    var result =
        client.createTransaction(
            1L, new TransactionRequest(1L, BigDecimal.valueOf(100), "INCOME", "SALARY", "Test"));
    Assert.assertFalse(result);
  }

  @Test
  public void createClient_withBadTokenUrl_failsGracefully() {
    var client =
        new ClientDataClient(
            "http://localhost:1", "http://localhost:1/token", "client-id", "secret");
    var result =
        client.createClient(new ClientRequest("test", "test@test.com", "+71234567890", 1L));
    Assert.assertTrue(result.isEmpty());
  }
}
