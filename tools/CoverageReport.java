import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.IBundleCoverage;
import org.jacoco.core.analysis.ICoverageNode;
import org.jacoco.core.tools.ExecFileLoader;
import org.jacoco.report.DirectorySourceFileLocator;
import org.jacoco.report.FileMultiReportOutput;
import org.jacoco.report.IReportVisitor;
import org.jacoco.report.csv.CSVFormatter;
import org.jacoco.report.html.HTMLFormatter;

/**
 * Developer tool: writes JaCoCo HTML and CSV coverage reports from an execution data file,
 * using the JaCoCo reporting API (the same reports the Maven coverage profile produces).
 */
public final class CoverageReport {

  private CoverageReport() {
  }

  /**
   * Writes the reports and prints the line, branch and method totals.
   *
   * @param args execution file, classes directory, source directory, output directory, title
   * @throws IOException if a file cannot be read or written
   */
  public static void main(String[] args) throws IOException {
    ExecFileLoader loader = new ExecFileLoader();
    loader.load(new File(args[0]));
    CoverageBuilder builder = new CoverageBuilder();
    new Analyzer(loader.getExecutionDataStore(), builder).analyzeAll(new File(args[1]));
    IBundleCoverage bundle = builder.getBundle(args[4]);
    File out = new File(args[3]);
    out.mkdirs();

    IReportVisitor html =
        new HTMLFormatter().createVisitor(new FileMultiReportOutput(new File(out, "html")));
    html.visitInfo(loader.getSessionInfoStore().getInfos(),
        loader.getExecutionDataStore().getContents());
    html.visitBundle(bundle, new DirectorySourceFileLocator(new File(args[2]), "utf-8", 4));
    html.visitEnd();

    try (OutputStream csvFile = new FileOutputStream(new File(out, "coverage.csv"))) {
      IReportVisitor csv = new CSVFormatter().createVisitor(csvFile);
      csv.visitInfo(loader.getSessionInfoStore().getInfos(),
          loader.getExecutionDataStore().getContents());
      csv.visitBundle(bundle, null);
      csv.visitEnd();
    }

    for (ICoverageNode.CounterEntity entity : new ICoverageNode.CounterEntity[] {
        ICoverageNode.CounterEntity.LINE, ICoverageNode.CounterEntity.BRANCH,
        ICoverageNode.CounterEntity.METHOD}) {
      System.out.printf("%s coverage: %d/%d (%.1f%%)%n", entity,
          bundle.getCounter(entity).getCoveredCount(), bundle.getCounter(entity).getTotalCount(),
          100 * bundle.getCounter(entity).getCoveredRatio());
    }
  }
}
