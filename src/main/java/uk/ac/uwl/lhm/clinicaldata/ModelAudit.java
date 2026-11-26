package uk.ac.uwl.lhm.clinicaldata;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Stream;
import uk.ac.uwl.lhm.common.ContractViolation;
import uk.ac.uwl.lhm.domain.CostEstimate;
import uk.ac.uwl.lhm.domain.TreatmentCourse;

/**
 * Evaluates the OCL invariants that count over all objects of a class ({@code allInstances()}),
 * as the USE {@code check} command does, plus every course's own invariants. In Java an end
 * with upper bound 1 is a single field, so those bounds cannot break; what can break is
 * identity: two courses sharing a request, a review, an estimate, a decision or an agreement.
 */
public final class ModelAudit {

  private ModelAudit() {
  }

  /**
   * Audits a set of courses.
   *
   * @param courses every course in the store, as it would be after the change
   * @return the names of the broken constraints, in a fixed order; empty when all hold
   */
  public static List<String> audit(Collection<TreatmentCourse> courses) {
    List<String> broken = new ArrayList<>();
    for (TreatmentCourse course : courses) {
      try {
        course.checkInvariants();
      } catch (ContractViolation v) {
        broken.add(v.constraintId());
      }
    }
    // inv I_uniqueCourseId: TreatmentCourse.allInstances()->isUnique(c | c.courseId)
    check(broken, unique(courses.stream().map(TreatmentCourse::id)),
        "TreatmentCourse::I_uniqueCourseId");
    // inv M_request_course: a request starts at most one course
    check(broken, unique(courses.stream().map(c -> c.appointmentRequest().id())),
        "AppointmentRequest::M_request_course");
    // inv I_uniqueEstimateId (and M_estimate_parts: an estimate belongs to one course)
    check(broken, unique(estimates(courses).map(CostEstimate::id)),
        "CostEstimate::I_uniqueEstimateId");
    // inv M_review_parts: a review belongs to exactly one course
    check(broken, unique(courses.stream().flatMap(c -> c.review().stream())
        .map(r -> r.id())), "HistoryReview::M_review_parts");
    // inv M_decision_parts: a decision is about exactly one estimate
    check(broken, unique(present(estimates(courses), e -> e.decision().map(d -> d.id()))),
        "InsuranceDecision::M_decision_parts");
    // inv M_agreement_parts: an agreement is for exactly one estimate
    check(broken, unique(present(estimates(courses), e -> e.agreement().map(a -> a.id()))),
        "EstimateAgreement::M_agreement_parts");
    return broken;
  }

  private static Stream<CostEstimate> estimates(Collection<TreatmentCourse> courses) {
    return courses.stream().flatMap(c -> c.estimates().stream());
  }

  private static <T> Stream<Object> present(Stream<CostEstimate> estimates,
      Function<CostEstimate, java.util.Optional<T>> link) {
    return estimates.map(link).flatMap(java.util.Optional::stream).map(Objects::requireNonNull);
  }

  private static boolean unique(Stream<?> values) {
    List<?> all = values.toList();
    return all.size() == all.stream().distinct().count();
  }

  private static void check(List<String> broken, boolean holds, String constraintId) {
    if (!holds) {
      broken.add(constraintId);
    }
  }
}
