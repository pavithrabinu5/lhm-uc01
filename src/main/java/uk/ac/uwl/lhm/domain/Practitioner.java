package uk.ac.uwl.lhm.domain;

/** Red-phase stub. */
public final class Practitioner {
  private final PractitionerId id;

  public Practitioner(PractitionerId id, String displayName) {
    this.id = id;
  }

  public PractitionerId id() {
    return id;
  }
}
