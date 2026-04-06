package com.smartbalance.datagen.generator;

import com.smartbalance.datagen.client.ClientDataClient;
import com.smartbalance.datagen.config.DataGenProperties;
import com.smartbalance.datagen.model.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(DataGenProperties.class)
public class DataGenerator implements CommandLineRunner {

  private static final Logger log = LoggerFactory.getLogger(DataGenerator.class);

  private final DataGenProperties props;
  private final ClientDataClient client;
  private final AtomicInteger clientCount = new AtomicInteger();
  private final AtomicInteger accountCount = new AtomicInteger();
  private final AtomicLong txnCount = new AtomicLong();
  private final AtomicInteger errorCount = new AtomicInteger();

  private static final String TYPE_INCOME = "INCOME";

  @org.springframework.beans.factory.annotation.Autowired
  public DataGenerator(DataGenProperties props) {
    this(
        props,
        new ClientDataClient(
            props.baseUrl(), props.tokenUrl(), props.clientId(), props.clientSecret()));
  }

  public DataGenerator(DataGenProperties props, ClientDataClient client) {
    this.props = props;
    this.client = client;
  }

  @Override
  public void run(String... args) {
    log.info(
        "Starting data generation: {} clients, {} months, base-url={}",
        props.clients(),
        props.months(),
        props.baseUrl());

    long start = System.currentTimeMillis();

    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      List<List<Integer>> batches = partition(props.clients(), props.batchSize());

      for (List<Integer> batch : batches) {
        List<Runnable> tasks = batch.stream().<Runnable>map(i -> () -> generateClient(i)).toList();
        tasks.forEach(executor::submit);
      }
    }

    long elapsed = (System.currentTimeMillis() - start) / 1000;
    log.info(
        "Generation complete in {}s: {} clients, {} accounts, {} transactions, {} errors",
        elapsed,
        clientCount.get(),
        accountCount.get(),
        txnCount.get(),
        errorCount.get());
  }

  private void generateClient(int index) {
    long branchId = ((long) index % props.branches()) + 1;
    boolean premium = TransactionPatterns.isPremium(index);
    boolean inactive = TransactionPatterns.isInactive(index);

    var clientReq =
        new ClientRequest(
            "user_" + index,
            "user_" + index + "@smartbalance.com",
            "+7-999-" + String.format("%07d", index),
            branchId);

    var created = client.createClient(clientReq);
    if (created.isEmpty()) {
      errorCount.incrementAndGet();
      return;
    }

    long clientId = created.get().id();
    int count = clientCount.incrementAndGet();
    if (count % 500 == 0) {
      log.info("Generated {}/{} clients...", count, props.clients());
    }

    var checkingOpt = client.createAccount(clientId, new AccountRequest("CHECKING", "RUB"));
    var savingsOpt = client.createAccount(clientId, new AccountRequest("SAVINGS", "RUB"));
    var creditOpt = client.createAccount(clientId, new AccountRequest("CREDIT", "RUB"));

    if (checkingOpt.isEmpty() || savingsOpt.isEmpty() || creditOpt.isEmpty()) {
      errorCount.incrementAndGet();
      return;
    }

    accountCount.addAndGet(3);
    long checkingId = checkingOpt.get().id();
    long creditId = creditOpt.get().id();

    BigDecimal salary = TransactionPatterns.salary(premium);
    LocalDate startDate = LocalDate.now().minusMonths(props.months());
    LocalDate endDate = inactive ? LocalDate.now().minusMonths(3) : LocalDate.now();

    generateTransactions(clientId, checkingId, creditId, salary, startDate, endDate, premium);
  }

  private void generateTransactions(
      long clientId,
      long checkingId,
      long creditId,
      BigDecimal salary,
      LocalDate start,
      LocalDate end,
      boolean premium) {

    LocalDate current = start;
    while (!current.isAfter(end)) {
      // Salary on 5th
      if (current.getDayOfMonth() == 5) {
        sendTransaction(clientId, checkingId, salary, TYPE_INCOME, "SALARY", "Monthly salary");
      }
      // Salary on 20th (advance)
      if (current.getDayOfMonth() == 20) {
        BigDecimal advance = salary.multiply(BigDecimal.valueOf(0.4));
        sendTransaction(clientId, checkingId, advance, TYPE_INCOME, "SALARY", "Advance payment");
      }

      // Expenses: ~20 per month for regular, ~40 for premium
      int expensesPerMonth = premium ? 40 : 20;
      if (current.getDayOfMonth() <= expensesPerMonth) {
        BigDecimal amount = TransactionPatterns.expense(salary, current);
        String category = TransactionPatterns.expenseCategory();
        sendTransaction(clientId, checkingId, amount, "EXPENSE", category, null);
      }

      // Credit payment on 15th
      if (current.getDayOfMonth() == 15) {
        BigDecimal payment = TransactionPatterns.creditPayment(salary);
        sendTransaction(
            clientId, creditId, payment, TYPE_INCOME, "CREDIT_PAYMENT", "Monthly credit");
      }

      current = current.plusDays(1);
    }
  }

  private void sendTransaction(
      long clientId,
      long accountId,
      BigDecimal amount,
      String type,
      String category,
      String description) {
    var req = new TransactionRequest(accountId, amount, type, category, description);
    if (client.createTransaction(clientId, req)) {
      txnCount.incrementAndGet();
    } else {
      errorCount.incrementAndGet();
    }
  }

  private static List<List<Integer>> partition(int total, int batchSize) {
    List<List<Integer>> batches = new ArrayList<>();
    List<Integer> current = new ArrayList<>();
    for (int i = 0; i < total; i++) {
      current.add(i);
      if (current.size() >= batchSize) {
        batches.add(current);
        current = new ArrayList<>();
      }
    }
    if (!current.isEmpty()) {
      batches.add(current);
    }
    return batches;
  }
}
