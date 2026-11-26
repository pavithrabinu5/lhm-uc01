package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** The eleven identifier types from the A1 class diagram all reject null and blank values. */
class IdentifierTest {

  static Stream<Function<String, Object>> identifierFactories() {
    return List.<Function<String, Object>>of(
        PatientId::new, RequestId::new, CourseId::new, SnapshotId::new, ReviewId::new,
        EstimateId::new, AgreementId::new, PractitionerId::new, DecisionId::new, PolicyId::new,
        InsurerId::new).stream();
  }

  @ParameterizedTest
  @MethodSource("identifierFactories")
  @DisplayName("Every identifier type rejects null, empty and blank values")
  void rejectsMissingValues(Function<String, Object> factory) {
    assertThrows(NullPointerException.class, () -> factory.apply(null));
    assertThrows(IllegalArgumentException.class, () -> factory.apply(""));
    assertThrows(IllegalArgumentException.class, () -> factory.apply("   "));
  }

  @ParameterizedTest
  @MethodSource("identifierFactories")
  @DisplayName("Every identifier type keeps its value and prints it")
  void keepsValue(Function<String, Object> factory) {
    assertEquals("X-1", factory.apply("X-1").toString());
  }

  @Test
  @DisplayName("Identifiers are values: equal when their text is equal")
  void valueEquality() {
    assertEquals(new CourseId("C-0001"), new CourseId("C-0001"));
    assertNotEquals(new CourseId("C-0001"), new CourseId("C-0002"));
  }
}
