package lhm.edms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import lhm.common.ErrorCode;
import lhm.common.Result;
import lhm.domain.PatientDocument;
import lhm.domain.PatientId;
import lhm.domain.TreatmentCategory;
import lhm.external.SimulatedEdms;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The EDMS adapter keeps "no documents" apart from "could not fetch documents", and refuses a
 * reply that would mix up patients or that it cannot read (A1 7.1, 8.1, risk R01).
 */
class EDMSDocumentSourceTest {

  private static final PatientId AMIRA = new PatientId("P-1001");

  private static EdmsRecord letter(String patientRef, String category) {
    return new EdmsRecord("DOC-77", patientRef, LocalDate.of(2022, 6, 1), category,
        "Clinic letter: penicillin allergy");
  }

  @Test
  @DisplayName("Documents for the patient are returned and mapped to treatment categories")
  void documentsReturned() {
    SimulatedEdms edms = new SimulatedEdms();
    edms.addRecord(letter("P-1001", "CLINICAL_REPORT"));
    Result<List<PatientDocument>> result = new EDMSDocumentSource(edms).fetchDocuments(AMIRA);
    assertTrue(result.isSuccess());
    assertEquals(TreatmentCategory.CLINICAL_REPORT, result.value().get(0).category());
    assertEquals(AMIRA, result.value().get(0).patientId());
  }

  @Test
  @DisplayName("No documents is a normal, successful answer")
  void noDocumentsIsSuccess() {
    Result<List<PatientDocument>> result =
        new EDMSDocumentSource(new SimulatedEdms()).fetchDocuments(AMIRA);
    assertTrue(result.isSuccess());
    assertTrue(result.value().isEmpty());
  }

  @Test
  @DisplayName("An unavailable EDMS is a failure, never an empty history (A1 7.1)")
  void unavailableIsFailure() {
    SimulatedEdms edms = new SimulatedEdms();
    edms.setAvailable(false);
    Result<List<PatientDocument>> result = new EDMSDocumentSource(edms).fetchDocuments(AMIRA);
    assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
    assertEquals("EDMS unavailable: simulated outage", result.detail());
  }

  @Test
  @DisplayName("A document for another patient makes the whole reply a failure (risk R01)")
  void wrongPatientRefused() {
    SimulatedEdms edms = new SimulatedEdms();
    edms.addRecord(letter("P-1001", "CLINICAL_REPORT"));
    edms.injectMisdirectedRecord(AMIRA, letter("P-2002", "CLINICAL_REPORT"));
    Result<List<PatientDocument>> result = new EDMSDocumentSource(edms).fetchDocuments(AMIRA);
    assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
    assertEquals("EDMS returned document DOC-77 for another patient", result.detail());
  }

  @Test
  @DisplayName("An undated document is kept as a gap (A1 8.1); an untitled one is a failure")
  void incompleteRecords() {
    SimulatedEdms edms = new SimulatedEdms();
    edms.addRecord(new EdmsRecord("DOC-90", "P-1001", null, "CLINICAL_REPORT", "Undated letter"));
    Result<List<PatientDocument>> undated =
        new EDMSDocumentSource(edms).fetchDocuments(AMIRA);
    assertTrue(undated.isSuccess());
    assertEquals("DOC-90", undated.value().get(0).documentId());
    assertNull(undated.value().get(0).date());
    SimulatedEdms edms2 = new SimulatedEdms();
    edms2.addRecord(new EdmsRecord("DOC-91", "P-1001", LocalDate.of(2022, 6, 1),
        "CLINICAL_REPORT", " "));
    assertEquals("EDMS document DOC-91 has no title",
        new EDMSDocumentSource(edms2).fetchDocuments(AMIRA).detail());
  }

  @Test
  @DisplayName("A document the adapter cannot read is a failure, not silently dropped")
  void unreadableRefused() {
    SimulatedEdms edms = new SimulatedEdms();
    edms.addRecord(letter("P-1001", "XRAY-IMAGE"));
    Result<List<PatientDocument>> result = new EDMSDocumentSource(edms).fetchDocuments(AMIRA);
    assertEquals(ErrorCode.RETRIEVAL_FAILED, result.error());
    assertEquals("EDMS document DOC-77 has unknown category XRAY-IMAGE", result.detail());
  }
}
