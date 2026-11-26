package uk.ac.uwl.lhm.domain;

import java.util.Objects;

/** A company that provides insurance policies (case study: "a number of insurers"). */
public final class Insurer {

  private final InsurerId id;
  private final String name;

  /**
   * Creates an insurer.
   *
   * @param id the insurer identifier
   * @param name the company name
   */
  public Insurer(InsurerId id, String name) {
    this.id = Objects.requireNonNull(id, "id");
    this.name = Objects.requireNonNull(name, "name");
  }

  /**
   * Returns the identifier.
   *
   * @return the insurer identifier
   */
  public InsurerId id() {
    return id;
  }

  /**
   * Returns the company name.
   *
   * @return the name
   */
  public String name() {
    return name;
  }
}
