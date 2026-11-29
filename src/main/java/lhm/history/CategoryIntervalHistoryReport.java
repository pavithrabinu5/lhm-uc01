package lhm.history;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lhm.domain.HistorySnapshot;
import lhm.domain.TreatmentCategory;
import lhm.print.HistoryPrinter;
import lhm.print.PrintableHistoryDocument;

/**
 * The Refined Abstraction of the Bridge (A1 CategoryIntervalHistoryReport): the layout the case
 * study asks for, "showing different categories of Treatments during different time
 * intervals". Entries and EDMS documents are grouped by treatment category, then by calendar
 * year, oldest first. Limitations, including an explicit absence statement, come first so they
 * cannot be missed.
 */
public final class CategoryIntervalHistoryReport extends PatientHistoryReport {

  /**
   * Creates the report.
   *
   * @param printer the printer to delegate output to
   */
  public CategoryIntervalHistoryReport(HistoryPrinter printer) {
    super(printer);
  }

  /** What is printed in place of a missing document date. */
  static final String UNDATED = "date not recorded";

  /** Years in order, with the undated group (no year) last. */
  private static final Comparator<Integer> YEARS_THEN_UNDATED =
      Comparator.nullsLast(Comparator.naturalOrder());

  /** One printable line with the date and category it is sorted by. */
  private record Line(LocalDate date, TreatmentCategory category, String text) {
  }

  @Override
  protected PrintableHistoryDocument buildDocument(HistorySnapshot snapshot) {
    List<Line> lines = new ArrayList<>();
    snapshot.entries().forEach(e -> lines.add(new Line(e.date(), e.category(),
        e.date() + "  " + e.description())));
    snapshot.documents().forEach(d -> lines.add(new Line(d.date(), d.category(),
        (d.date() == null ? UNDATED : d.date()) + "  [EDMS " + d.documentId() + "] "
            + d.title())));
    // an undated document is kept, as a gap after the dated years (A1 8.1)
    lines.sort(Comparator.comparing(Line::date, Comparator.nullsLast(Comparator.naturalOrder())));

    Map<TreatmentCategory, Map<Integer, List<String>>> grouped = new TreeMap<>();
    for (Line line : lines) {
      Integer year = line.date() == null ? null : line.date().getYear();
      grouped.computeIfAbsent(line.category(), c -> new TreeMap<>(YEARS_THEN_UNDATED))
          .computeIfAbsent(year, y -> new ArrayList<>()).add(line.text());
    }

    List<PrintableHistoryDocument.Section> sections = new ArrayList<>();
    if (!snapshot.limitations().isBlank()) {
      sections.add(new PrintableHistoryDocument.Section("Limitations",
          List.of(snapshot.limitations())));
    }
    grouped.forEach((category, byYear) -> byYear.forEach((year, text) -> sections.add(
        new PrintableHistoryDocument.Section(category.label() + ": "
            + (year == null ? UNDATED : year), text))));
    return new PrintableHistoryDocument("LHM patient history by treatment category and year",
        snapshot.patientId(), snapshot.id(), sections,
        "Printed " + snapshot.assembledAt() + ". Confirm receipt when recording the review.");
  }
}
