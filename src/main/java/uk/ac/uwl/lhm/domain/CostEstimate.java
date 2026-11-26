package uk.ac.uwl.lhm.domain;

import java.util.Optional;

/**
 * A priced proposal for the course. This first increment has no agreement yet; the estimate
 * rules are added in the next test-driven cycle.
 */
public final class CostEstimate {

  /**
   * Returns the agreement to this estimate, if any.
   *
   * @return no agreement in this increment
   */
  public Optional<Object> agreement() {
    return Optional.empty();
  }
}
