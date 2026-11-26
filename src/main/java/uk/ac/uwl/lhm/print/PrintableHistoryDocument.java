package uk.ac.uwl.lhm.print;

import java.util.List;
import uk.ac.uwl.lhm.domain.PatientId;
import uk.ac.uwl.lhm.domain.SnapshotId;

/** Red-phase stub. @param title t @param patientId p @param snapshotId s @param sections x @param footer f */
public record PrintableHistoryDocument(String title, PatientId patientId, SnapshotId snapshotId, List<Section> sections, String footer) {
  /** Stub. @param heading h @param lines l */
  public record Section(String heading, List<String> lines) {
  }

  public String render() {
    throw new UnsupportedOperationException("not implemented");
  }
}
