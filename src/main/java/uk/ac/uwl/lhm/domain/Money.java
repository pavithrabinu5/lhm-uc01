package uk.ac.uwl.lhm.domain;

import java.math.BigDecimal;
import java.util.Currency;

/**
 * Money (red-phase stub).
 *
 * @param amount amount
 * @param currency currency
 */
public record Money(BigDecimal amount, Currency currency) {
  /** Stub. @param a amount @return money */
  public static Money gbp(String a) {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @return flag */
  public boolean isPositive() {
    throw new UnsupportedOperationException("not implemented");
  }

  /** Stub. @param o other @return sum */
  public Money plus(Money o) {
    throw new UnsupportedOperationException("not implemented");
  }
}
