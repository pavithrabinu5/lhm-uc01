package uk.ac.uwl.lhm.domain;

import java.util.Objects;

/** A practitioner who can be allocated as a patient's contact. Identity is the identifier. */
public final class Practitioner {

  private final PractitionerId id;
  private final String displayName;

  /**
   * Creates a practitioner.
   *
   * @param id the practitioner identifier
   * @param displayName the name shown to staff, for example "Dr Sarah Patel"
   */
  public Practitioner(PractitionerId id, String displayName) {
    this.id = Objects.requireNonNull(id, "id");
    this.displayName = Objects.requireNonNull(displayName, "displayName");
  }

  /**
   * Returns the identifier.
   *
   * @return the practitioner identifier
   */
  public PractitionerId id() {
    return id;
  }

  /**
   * Returns the display name.
   *
   * @return the name shown to staff
   */
  public String displayName() {
    return displayName;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Practitioner && ((Practitioner) other).id.equals(id);
  }

  @Override
  public int hashCode() {
    return id.hashCode();
  }

  @Override
  public String toString() {
    return id + " " + displayName;
  }
}
