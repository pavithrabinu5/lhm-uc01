package lhm.print;

import java.util.List;
import java.util.Objects;
import lhm.domain.PatientId;
import lhm.domain.SnapshotId;

/**
 * A history laid out for printing, independent of any printer (A1 PrintableHistoryDocument).
 * The report side of the Bridge builds it; the printer side outputs it.
 *
 * @param title the document title
 * @param patientId the patient
 * @param snapshotId the snapshot the printout shows, so a review can name it
 * @param sections the body, in print order
 * @param footer the closing line
 */
public record PrintableHistoryDocument(String title, PatientId patientId, SnapshotId snapshotId,
    List<Section> sections, String footer) {

  /**
   * Copies the sections so the document cannot change after it is built.
   *
   * @param title the document title
   * @param patientId the patient
   * @param snapshotId the snapshot the printout shows, so a review can name it
   * @param sections the body, in print order
   * @param footer the closing line
   */
  public PrintableHistoryDocument {
    Objects.requireNonNull(title, "title");
    Objects.requireNonNull(patientId, "patientId");
    Objects.requireNonNull(snapshotId, "snapshotId");
    sections = List.copyOf(sections);
    footer = Objects.toString(footer, "");
  }

  /**
   * One headed block of lines.
   *
   * @param heading the heading
   * @param lines the lines under it
   */
  public record Section(String heading, List<String> lines) {

    /**
     * Copies the lines.
     *
     * @param heading the heading
     * @param lines the lines under it
     */
    public Section {
      Objects.requireNonNull(heading, "heading");
      lines = List.copyOf(lines);
    }
  }

  /**
   * Renders the document as plain text.
   *
   * @return the text to print
   */
  public String render() {
    StringBuilder text = new StringBuilder(title).append(System.lineSeparator());
    text.append("Patient ").append(patientId).append("   Snapshot ").append(snapshotId)
        .append(System.lineSeparator());
    for (Section section : sections) {
      text.append(System.lineSeparator()).append(section.heading()).append(System.lineSeparator());
      for (String line : section.lines()) {
        text.append("  ").append(line).append(System.lineSeparator());
      }
    }
    return text.append(System.lineSeparator()).append(footer).append(System.lineSeparator())
        .toString();
  }
}
