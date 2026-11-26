package uk.ac.uwl.lhm.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static uk.ac.uwl.lhm.domain.Fixtures.estimate;
import static uk.ac.uwl.lhm.domain.Fixtures.james;
import static uk.ac.uwl.lhm.domain.Fixtures.sarah;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.uwl.lhm.common.ContractViolation;

/** Cost estimates and revisions (BR-08, BR-09, BR-10). */
class EstimateTest {

  @ParameterizedTest(name = "amount {0} is rejected")
  @ValueSource(strings = {"0.00", "-0.01", "-100.00"})
  @DisplayName("inv E_positiveAmount: zero and negative amounts are rejected (boundary at 0.01)")
  void nonPositiveRejected(String amount) {
    ContractViolation v =
        assertThrows(ContractViolation.class, () -> estimate("E-9", sarah(), amount));
    assertEquals("CostEstimate::E_positiveAmount", v.constraintId());
  }

  @Test
  @DisplayName("The smallest positive amount, 0.01, is accepted")
  void smallestAmountAccepted() {
    assertEquals(Money.gbp("0.01"), estimate("E-9", sarah(), "0.01").amount());
  }

  @Test
  @DisplayName("inv E_servicesStated: the proposed services must be described")
  void servicesStated() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new CostEstimate(new EstimateId("E-9"), Fixtures.T2, "  ", Money.gbp("10"), sarah()));
    assertEquals("CostEstimate::E_servicesStated", v.constraintId());
  }

  @Test
  @DisplayName("inv M_estimate_parts: an estimate needs the practitioner who prepared it")
  void preparerRequired() {
    ContractViolation v = assertThrows(ContractViolation.class,
        () -> new CostEstimate(new EstimateId("E-9"), Fixtures.T2, "x", Money.gbp("10"), null));
    assertEquals("CostEstimate::M_estimate_parts", v.constraintId());
  }

  @Test
  @DisplayName("addEstimate adds the estimate and makes it current (posts estimateAdded, "
      + "becomesCurrent)")
  void addEstimate() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    assertEquals(1, course.estimates().size());
    assertEquals(new EstimateId("E-0001"), course.currentEstimate().orElseThrow().id());
  }

  @Test
  @DisplayName("A revision keeps the earlier version and becomes current (posts olderKept, "
      + "becomesCurrent)")
  void revisionKeepsHistory() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    course.addEstimate(estimate("E-0002", sarah(), "900.00"));
    assertEquals(List.of(new EstimateId("E-0001"), new EstimateId("E-0002")),
        course.estimates().stream().map(CostEstimate::id).toList());
    assertEquals(new EstimateId("E-0002"), course.currentEstimate().orElseThrow().id());
    assertTrue(course.estimate(new EstimateId("E-0001")).isPresent());
    assertTrue(course.estimate(new EstimateId("E-7")).isEmpty());
  }

  @Test
  @DisplayName("pre reviewRecorded: no estimate before the history review")
  void estimateNeedsReview() {
    TreatmentCourse course = Fixtures.allocatedCourse();
    assertPre("TreatmentCourse::addEstimate pre reviewRecorded",
        () -> course.addEstimate(estimate("E-1", sarah(), "10")));
  }

  @Test
  @DisplayName("pre preparedByContact: only the contact practitioner prepares estimates")
  void preparedByContact() {
    TreatmentCourse course = Fixtures.reviewedCourse();
    assertPre("TreatmentCourse::addEstimate pre preparedByContact",
        () -> course.addEstimate(estimate("E-1", james(), "10")));
  }

  @Test
  @DisplayName("pre newEstimate: the same estimate version cannot be added twice")
  void newEstimateOnly() {
    TreatmentCourse course = Fixtures.estimatedCourse();
    assertPre("TreatmentCourse::addEstimate pre newEstimate",
        () -> course.addEstimate(estimate("E-0001", sarah(), "10")));
  }

  @Test
  @DisplayName("inv E_currentSubsetsEstimates and M_course_current: one current estimate, "
      + "taken from the course's estimates")
  void currentSubsetsEstimates() {
    CostEstimate e1 = estimate("E-1", sarah(), "10");
    CostEstimate e2 = estimate("E-2", sarah(), "10");
    assertTrue(TreatmentCourse.currentSubsetsEstimates(List.of(), null));
    assertTrue(TreatmentCourse.currentSubsetsEstimates(List.of(e1), e1));
    assertFalse(TreatmentCourse.currentSubsetsEstimates(List.of(e1), e2));
  }

  @Test
  @DisplayName("inv E_estimatesByContact: every estimate is by the contact practitioner")
  void estimatesByContact() {
    assertTrue(TreatmentCourse.estimatesByContact(List.of(), null));
    assertTrue(TreatmentCourse.estimatesByContact(List.of(estimate("E-1", sarah(), "1")), sarah()));
    assertFalse(TreatmentCourse.estimatesByContact(List.of(estimate("E-1", james(), "1")),
        sarah()));
  }

  static void assertPre(String id, org.junit.jupiter.api.function.Executable action) {
    ContractViolation v = assertThrows(ContractViolation.class, action);
    assertEquals(ContractViolation.Kind.PRE, v.kind());
    assertEquals(id, v.constraintId());
  }
}
