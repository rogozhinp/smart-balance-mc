package com.smartbalance.datagen;

import com.smartbalance.datagen.generator.TransactionPatterns;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.testng.Assert;
import org.testng.annotations.Test;

public class TransactionPatternsTest {

  @Test
  public void salary_regularClient_withinExpectedRange() {
    for (int i = 0; i < 100; i++) {
      BigDecimal salary = TransactionPatterns.salary(false);
      Assert.assertTrue(salary.doubleValue() >= 30_000, "Salary too low: " + salary);
    }
  }

  @Test
  public void salary_premiumClient_higherAverage() {
    double sum = 0;
    int n = 100;
    for (int i = 0; i < n; i++) {
      sum += TransactionPatterns.salary(true).doubleValue();
    }
    double avg = sum / n;
    Assert.assertTrue(avg > 150_000, "Premium average salary too low: " + avg);
  }

  @Test
  public void expense_positiveAmount() {
    BigDecimal income = BigDecimal.valueOf(100_000);
    for (int i = 0; i < 50; i++) {
      BigDecimal expense = TransactionPatterns.expense(income, LocalDate.of(2026, 6, 15));
      Assert.assertTrue(expense.doubleValue() >= 100, "Expense too low: " + expense);
    }
  }

  @Test
  public void expense_decemberHigher() {
    BigDecimal income = BigDecimal.valueOf(100_000);
    double sumDec = 0;
    double sumJun = 0;
    int n = 200;
    for (int i = 0; i < n; i++) {
      sumDec += TransactionPatterns.expense(income, LocalDate.of(2026, 12, 15)).doubleValue();
      sumJun += TransactionPatterns.expense(income, LocalDate.of(2026, 6, 15)).doubleValue();
    }
    Assert.assertTrue(
        sumDec / n > sumJun / n, "December spending should be higher than June on average");
  }

  @Test
  public void expenseCategory_returnsValidCategory() {
    for (int i = 0; i < 50; i++) {
      String cat = TransactionPatterns.expenseCategory();
      Assert.assertNotNull(cat);
      Assert.assertFalse(cat.isEmpty());
    }
  }

  @Test
  public void creditPayment_positive() {
    BigDecimal payment = TransactionPatterns.creditPayment(BigDecimal.valueOf(100_000));
    Assert.assertTrue(payment.doubleValue() > 0);
  }

  @Test
  public void isPremium_5percent() {
    int count = 0;
    for (int i = 0; i < 100; i++) {
      if (TransactionPatterns.isPremium(i)) count++;
    }
    Assert.assertEquals(count, 5);
  }

  @Test
  public void isInactive_about10percent() {
    int count = 0;
    for (int i = 0; i < 100; i++) {
      if (TransactionPatterns.isInactive(i)) count++;
    }
    Assert.assertTrue(count >= 5 && count <= 15, "Inactive count: " + count);
  }
}
