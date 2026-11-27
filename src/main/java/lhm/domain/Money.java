package lhm.domain;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * An amount of money in one currency, kept to the minor unit (pence). A1 uses Money for cost
 * estimates and insurer surcharges; the case study gives no pricing formula, so none is modelled.
 *
 * @param amount the amount, normalised to two decimal places
 * @param currency the currency
 */
public record Money(BigDecimal amount, Currency currency) {

  private static final Currency GBP = Currency.getInstance("GBP");

  /**
   * Validates the components and normalises the scale.
   *
   * @param amount the amount, normalised to two decimal places
   * @param currency the currency
   * @throws IllegalArgumentException if the amount has fractions of a minor unit
   */
  public Money {
    Objects.requireNonNull(amount, "amount");
    Objects.requireNonNull(currency, "currency");
    try {
      amount = amount.setScale(currency.getDefaultFractionDigits());
    } catch (ArithmeticException e) {
      throw new IllegalArgumentException("amount has fractions of a penny: " + amount, e);
    }
  }

  /**
   * Creates an amount in pounds sterling.
   *
   * @param amount the amount as text, for example "1250.00"
   * @return the money value
   */
  public static Money gbp(String amount) {
    return new Money(new BigDecimal(amount), GBP);
  }

  /**
   * Tells whether the amount is above zero (used by OCL E_positiveAmount).
   *
   * @return true when the amount is positive
   */
  public boolean isPositive() {
    return amount.signum() > 0;
  }

  /**
   * Adds another amount of the same currency.
   *
   * @param other the amount to add
   * @return the sum
   * @throws IllegalArgumentException if the currencies differ
   */
  public Money plus(Money other) {
    if (!currency.equals(other.currency)) {
      throw new IllegalArgumentException(
          "currency mismatch: " + currency + " and " + other.currency);
    }
    return new Money(amount.add(other.amount), currency);
  }

  @Override
  public String toString() {
    return currency.getCurrencyCode() + " " + amount.toPlainString();
  }
}
