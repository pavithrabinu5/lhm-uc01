package lhm.domain;

/**
 * Identifier of a snapshot (A1 class diagram type {@code SnapshotId}).
 *
 * @param value the identifier text, never blank
 */
public record SnapshotId(String value) {

  /**
   * Rejects a missing or blank identifier.
   *
   * @param value the identifier text, never blank
   */
  public SnapshotId {
    Identifiers.requireText(value, "SnapshotId");
  }

  @Override
  public String toString() {
    return value;
  }
}
