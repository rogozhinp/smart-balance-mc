package com.smartbalance.datagen.generator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

public final class TransactionPatterns {

  private static final String[] EXPENSE_CATEGORIES = {
    "FOOD",
    "FOOD",
    "FOOD", // 30%
    "RENT",
    "RENT",
    "RENT", // ~25% (approximation via weighting)
    "TRANSPORT",
    "TRANSPORT", // ~15%
    "ENTERTAINMENT", // ~10%
    "UTILITIES", // ~10%
    "HEALTHCARE" // ~10%
  };

  private TransactionPatterns() {}

  public static BigDecimal salary(boolean premium) {
    double base = premium ? 300_000 : 80_000;
    double stddev = premium ? 100_000 : 30_000;
    double salary = ThreadLocalRandom.current().nextGaussian() * stddev + base;
    salary = Math.max(30_000, salary);
    return BigDecimal.valueOf(salary).setScale(2, RoundingMode.HALF_UP);
  }

  public static BigDecimal expense(BigDecimal monthlyIncome, LocalDate date) {
    double base = monthlyIncome.doubleValue() * 0.03;
    double seasonality = seasonalMultiplier(date.getMonthValue());
    double amount = (ThreadLocalRandom.current().nextDouble(0.2, 1.5) * base) * seasonality;
    return BigDecimal.valueOf(Math.max(100, amount)).setScale(2, RoundingMode.HALF_UP);
  }

  public static String expenseCategory() {
    return EXPENSE_CATEGORIES[ThreadLocalRandom.current().nextInt(EXPENSE_CATEGORIES.length)];
  }

  public static BigDecimal creditPayment(BigDecimal salary) {
    double rate = 0.15;
    double payment = salary.doubleValue() * 0.2 * (1 + rate / 12);
    return BigDecimal.valueOf(payment).setScale(2, RoundingMode.HALF_UP);
  }

  public static boolean isPremium(int clientIndex) {
    return clientIndex % 20 == 0; // 5%
  }

  public static boolean isInactive(int clientIndex) {
    return clientIndex % 10 == 0 && !isPremium(clientIndex); // ~10%
  }

  private static double seasonalMultiplier(int month) {
    return switch (month) {
      case 12 -> 1.5;
      case 1 -> 0.7;
      case 11 -> 1.2;
      default -> 1.0;
    };
  }
}
