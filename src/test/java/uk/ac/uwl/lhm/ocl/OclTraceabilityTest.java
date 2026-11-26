package uk.ac.uwl.lhm.ocl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Traceability from the OCL specification to the code and the tests (Task 2 and Task 3). It
 * reads ocl/LHM_UC01.use, lists every invariant, precondition and postcondition, and checks
 * that each one is implemented under its OCL name in the main code and named in a test.
 */
class OclTraceabilityTest {

  private static final Path MODEL = Path.of("ocl/LHM_UC01.use");
  private static final Pattern CLASS = Pattern.compile("^class (\\w+)");
  private static final Pattern OPERATION = Pattern.compile("^  (\\w+)\\(");
  private static final Pattern PRE_POST = Pattern.compile("^\\s+(pre|post) (\\w+):");
  private static final Pattern INVARIANT = Pattern.compile("^context (\\w+) inv (\\w+):");

  /** Model classes that exist only to state the system and store contracts in USE. */
  private static final Set<String> HELPERS = Set.of("Result");

  private static final Set<String> CONSTRAINTS = new LinkedHashSet<>();
  private static String mainCode;
  private static String testCode;

  @BeforeAll
  static void read() throws IOException {
    String cls = "";
    String op = "";
    for (String line : Files.readAllLines(MODEL)) {
      Matcher m;
      if ((m = CLASS.matcher(line)).find()) {
        cls = m.group(1);
      } else if ((m = OPERATION.matcher(line)).find()) {
        op = m.group(1);
      } else if ((m = PRE_POST.matcher(line)).find()) {
        CONSTRAINTS.add(cls + "::" + op + " " + m.group(1) + " " + m.group(2));
      } else if ((m = INVARIANT.matcher(line)).find()) {
        CONSTRAINTS.add(m.group(1) + "::" + m.group(2));
      }
    }
    CONSTRAINTS.removeIf(c -> HELPERS.contains(c.substring(0, c.indexOf(':'))));
    mainCode = readAll(Path.of("src/main/java"));
    testCode = readAll(Path.of("src/test/java")).replace(readAll(Path.of(
        "src/test/java/uk/ac/uwl/lhm/ocl")), "");
  }

  private static String readAll(Path root) throws IOException {
    try (Stream<Path> files = Files.walk(root)) {
      return files.filter(f -> f.toString().endsWith(".java")).map(f -> {
        try {
          return Files.readString(f);
        } catch (IOException e) {
          throw new IllegalStateException(e);
        }
      }).collect(Collectors.joining("\n"));
    }
  }

  @Test
  @DisplayName("The specification has the expected number of constraints")
  void counts() {
    long invariants = CONSTRAINTS.stream().filter(c -> !c.contains(" ")).count();
    long pres = CONSTRAINTS.stream().filter(c -> c.contains(" pre ")).count();
    long posts = CONSTRAINTS.stream().filter(c -> c.contains(" post ")).count();
    assertEquals(34, invariants);
    assertEquals(24, pres);
    assertEquals(32, posts);
  }

  /**
   * Upper bounds of 1 that Java enforces by the field type itself: a single field cannot hold a
   * second object, so there is no run-time check to write (see TreatmentCourse).
   */
  private static final Set<String> STRUCTURAL = Set.of("TreatmentCourse::M_course_contact",
      "TreatmentCourse::M_course_review", "TreatmentCourse::M_course_current");

  /**
   * The full constraint names that the main code passes to a check: qualified string literals,
   * {@code SYSTEM + "op pre|post name"}, and the names built inside
   * {@code LHMPracticeManagementSystem.change} from the operation and failure postcondition
   * arguments (each changing operation also checks {@code pre courseExists} there).
   */
  private static Set<String> checkedInCode() {
    Set<String> found = new LinkedHashSet<>();
    Matcher m = Pattern.compile("\"(\\w+::\\w+(?: (?:pre|post) \\w+)?)\"").matcher(mainCode);
    while (m.find()) {
      found.add(m.group(1));
    }
    m = Pattern.compile("SYSTEM \\+ \"(\\w+ (?:pre|post) \\w+)\"").matcher(mainCode);
    while (m.find()) {
      found.add("LHMPracticeManagementSystem::" + m.group(1));
    }
    m = Pattern.compile("change\\(courseId, caller,\\s+InitiationAction\\.\\w+,\\s+\"(\\w+)\","
        + "\\s+\"(\\w+)\"").matcher(mainCode);
    while (m.find()) {
      found.add("LHMPracticeManagementSystem::" + m.group(1) + " post " + m.group(2));
      found.add("LHMPracticeManagementSystem::" + m.group(1) + " pre courseExists");
    }
    return found;
  }

  @Test
  @DisplayName("Every OCL constraint is checked in the code under its full OCL name")
  void implemented() {
    Set<String> checked = checkedInCode();
    List<String> missing = new ArrayList<>();
    for (String constraint : CONSTRAINTS) {
      if (!checked.contains(constraint) && !STRUCTURAL.contains(constraint)) {
        missing.add(constraint);
      }
    }
    assertEquals(List.of(), missing);
  }

  /** The test methods of all test classes, each with its annotations (one string per test). */
  private static List<String> testMethods() {
    List<String> methods = new ArrayList<>();
    for (String file : testCode.split("(?=\\npackage uk\\.ac\\.uwl\\.lhm)")) {
      String[] parts = file.split("(?=\\n  +@(?:Test|ParameterizedTest)\\b)");
      methods.addAll(List.of(parts).subList(1, parts.length));
    }
    return methods;
  }

  @Test
  @DisplayName("Every OCL constraint is named by a test of its own operation or class")
  void tested() {
    List<String> methods = testMethods();
    List<String> untested = new ArrayList<>();
    for (String constraint : CONSTRAINTS) {
      String name = constraint.substring(constraint.lastIndexOf(constraint.contains(" ") ? ' '
          : ':') + 1);
      String scope = constraint.contains(" ")
          ? constraint.substring(constraint.indexOf("::") + 2, constraint.indexOf(' ')) : "";
      if (methods.stream().noneMatch(t -> t.contains(name) && t.contains(scope))) {
        untested.add(constraint);
      }
    }
    assertEquals(List.of(), untested);
  }

  @Test
  @DisplayName("Every constraint name used in the code exists in the OCL specification")
  void noConstraintOutsideTheSpecification() {
    Pattern qualified = Pattern.compile("\"(\\w+::\\w+(?: (?:pre|post) \\w+)?)\"");
    Pattern system = Pattern.compile("SYSTEM \\+ \"(\\w+ (?:pre|post) \\w+)\"");
    List<String> unknown = new ArrayList<>();
    Matcher m = qualified.matcher(mainCode);
    while (m.find()) {
      if (!CONSTRAINTS.contains(m.group(1))) {
        unknown.add(m.group(1));
      }
    }
    m = system.matcher(mainCode);
    while (m.find()) {
      if (!CONSTRAINTS.contains("LHMPracticeManagementSystem::" + m.group(1))) {
        unknown.add("LHMPracticeManagementSystem::" + m.group(1));
      }
    }
    assertEquals(List.of(), unknown);
  }

  @Test
  @DisplayName("The query isInitiationSatisfied exists on TreatmentCourse")
  void query() {
    assertTrue(mainCode.contains("public boolean isInitiationSatisfied()"));
  }
}
