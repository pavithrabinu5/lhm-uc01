package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Money is tested with equivalence partitions (negative, zero, positive) and boundary values
 * around zero and around the two-decimal limit of pounds and pence.
 */
class MoneyTest {

  @ParameterizedTest(name = "{0} -> positive = {1}")
  @CsvSource({"-0.01, false", "0.00, false", "0.01, true", "1250.00, true"})
  @DisplayName("isPositive: boundary values around zero")
  void positiveBoundaries(String amount, boolean positive) {
    assertEquals(positive, Money.gbp(amount).isPositive());
  }

  @Test
  @DisplayName("Amounts are kept to pence, so 10 and 10.00 are equal")
  void scaleIsNormalised() {
    assertEquals(Money.gbp("10"), Money.gbp("10.00"));
    assertEquals(new BigDecimal("10.00"), Money.gbp("10").amount());
  }

  @Test
  @DisplayName("Fractions of a penny are rejected rather than silently rounded")
  void subPennyRejected() {
    assertThrows(IllegalArgumentException.class, () -> Money.gbp("0.001"));
  }

  @Test
  @DisplayName("Adding money of the same currency adds the amounts")
  void plusSameCurrency() {
    assertEquals(Money.gbp("1325.00"), Money.gbp("1250.00").plus(Money.gbp("75.00")));
  }

  @Test
  @DisplayName("Adding different currencies is refused")
  void plusDifferentCurrency() {
    Money euros = new Money(new BigDecimal("5.00"), Currency.getInstance("EUR"));
    assertThrows(IllegalArgumentException.class, () -> Money.gbp("1.00").plus(euros));
  }

  @Test
  @DisplayName("Amount and currency are required")
  void nullsRejected() {
    assertThrows(NullPointerException.class, () -> new Money(null, Currency.getInstance("GBP")));
    assertThrows(NullPointerException.class, () -> new Money(BigDecimal.ONE, null));
  }

  @Test
  @DisplayName("Money prints as currency and amount")
  void printsReadably() {
    assertEquals("GBP 75.00", Money.gbp("75").toString());
    assertFalse(Money.gbp("0").isPositive());
    assertTrue(Money.gbp("0.01").isPositive());
  }
}
