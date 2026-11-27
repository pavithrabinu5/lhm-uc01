package lhm.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks that the packages follow A1 Composition A: each component package depends only on the
 * components it requires, the dependencies form no cycle, and Treatment Management never names
 * a concrete store, printer, EDMS or insurer class. The dependencies are read from the source
 * code, so the test fails as soon as a forbidden dependency is written.
 */
class ArchitectureTest {

  private static final Path MAIN = Path.of("src/main/java/lhm");
  /** A reference to another package: an import or a qualified name such as lhm.domain.Money. */
  private static final Pattern REFERENCE =
      Pattern.compile("(?<![\\w.])lhm\\.([a-z]\\w*)\\.[A-Z]");

  /** Allowed dependencies of each package, from the A1 component diagrams (Figures 5-8). */
  private static final Map<String, Set<String>> ALLOWED = Map.ofEntries(
      Map.entry("common", Set.of()),
      Map.entry("domain", Set.of("common")),
      Map.entry("staffaccess", Set.of("domain", "common")),
      Map.entry("clinicaldata", Set.of("domain", "common")),
      Map.entry("edms", Set.of("domain", "common")),
      Map.entry("print", Set.of("domain", "common")),
      Map.entry("insurance", Set.of("domain", "common")),
      Map.entry("history", Set.of("clinicaldata", "edms", "print", "domain", "common")),
      Map.entry("treatment",
          Set.of("clinicaldata", "history", "insurance", "staffaccess", "domain", "common")),
      Map.entry("external", Set.of("edms", "insurance", "domain", "common")),
      Map.entry("app", Set.of("treatment", "clinicaldata", "history", "insurance",
          "staffaccess", "edms", "print", "external", "domain", "common")));

  private static final Map<String, Set<String>> ACTUAL = new TreeMap<>();

  @BeforeAll
  static void readDependencies() throws IOException {
    try (Stream<Path> files = Files.walk(MAIN)) {
      for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
        String from = MAIN.relativize(file).getName(0).toString();
        Set<String> deps = ACTUAL.computeIfAbsent(from, k -> new TreeSet<>());
        Matcher m = REFERENCE.matcher(Files.readString(file));
        while (m.find()) {
          if (!m.group(1).equals(from)) {
            deps.add(m.group(1));
          }
        }
      }
    }
  }

  @Test
  @DisplayName("Every package is one of the planned component packages")
  void knownPackages() {
    assertEquals(ALLOWED.keySet(), ACTUAL.keySet());
  }

  @Test
  @DisplayName("Each component depends only on the components it requires in A1")
  void allowedDependencies() {
    List<String> violations = new ArrayList<>();
    ACTUAL.forEach((from, deps) -> deps.stream()
        .filter(to -> !ALLOWED.get(from).contains(to))
        .forEach(to -> violations.add(from + " -> " + to)));
    assertEquals(List.of(), violations);
  }

  @Test
  @DisplayName("The package dependencies form no cycle")
  void acyclic() {
    Set<String> done = new TreeSet<>();
    for (String start : ACTUAL.keySet()) {
      assertTrue(noCycle(start, new TreeSet<>(), done), "cycle through " + start);
    }
  }

  @Test
  @DisplayName("Treatment Management names no concrete store, printer, EDMS or insurer class")
  void treatmentUsesInterfacesOnly() throws IOException {
    Pattern concrete = Pattern.compile(
        "InMemory\\w+Store|Simulated\\w+|EDMSDocumentSource|\\w+HistoryPrinter|"
            + "InsuranceManagement|HistoryService|CategoryIntervalHistoryReport");
    try (Stream<Path> files = Files.walk(MAIN.resolve("treatment"))) {
      for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
        Matcher m = concrete.matcher(Files.readString(file));
        assertTrue(!m.find(), file.getFileName() + " names " + (m.hitEnd() ? "" : m.group()));
      }
    }
  }

  private static boolean noCycle(String node, Set<String> path, Set<String> done) {
    if (done.contains(node)) {
      return true;
    }
    if (!path.add(node)) {
      return false;
    }
    for (String next : ACTUAL.getOrDefault(node, Set.of())) {
      if (!noCycle(next, path, done)) {
        return false;
      }
    }
    path.remove(node);
    done.add(node);
    return true;
  }
}
