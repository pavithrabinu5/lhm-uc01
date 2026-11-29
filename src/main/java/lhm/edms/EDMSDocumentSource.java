package lhm.edms;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lhm.common.ErrorCode;
import lhm.common.Result;
import lhm.domain.PatientDocument;
import lhm.domain.PatientId;
import lhm.domain.TreatmentCategory;

/**
 * Adapter from the external EDMS to {@link PatientDocumentSource} (A1 EDMSDocumentSource). It is
 * an integration adapter, not part of the Bridge. It guards against risk R01: a record for
 * another patient, or one it cannot read, turns the whole reply into a failure rather than
 * being passed on or silently dropped.
 */
public final class EDMSDocumentSource implements PatientDocumentSource {

  private final EdmsClient client;

  /**
   * Creates the adapter.
   *
   * @param client the exchange with the external EDMS
   */
  public EDMSDocumentSource(EdmsClient client) {
    this.client = Objects.requireNonNull(client, "client");
  }

  @Override
  public Result<List<PatientDocument>> fetchDocuments(PatientId patientId) {
    List<EdmsRecord> records;
    try {
      records = client.findByPatientReference(patientId.value());
    } catch (EdmsUnavailableException e) {
      return Result.failure(ErrorCode.RETRIEVAL_FAILED, "EDMS unavailable: " + e.getMessage());
    }
    List<PatientDocument> documents = new ArrayList<>();
    for (EdmsRecord record : records) {
      if (!patientId.value().equals(record.patientReference())) {
        return Result.failure(ErrorCode.RETRIEVAL_FAILED,
            "EDMS returned document " + record.documentId() + " for another patient");
      }
      if (record.date() == null) {
        return Result.failure(ErrorCode.RETRIEVAL_FAILED,
            "EDMS document " + record.documentId() + " has no date");
      }
      if (record.title() == null || record.title().isBlank()) {
        return Result.failure(ErrorCode.RETRIEVAL_FAILED,
            "EDMS document " + record.documentId() + " has no title");
      }
      TreatmentCategory category = categoryOf(record.categoryCode());
      if (category == null) {
        return Result.failure(ErrorCode.RETRIEVAL_FAILED, "EDMS document " + record.documentId()
            + " has unknown category " + record.categoryCode());
      }
      documents.add(new PatientDocument(record.documentId(), patientId, record.date(), category,
          record.title()));
    }
    return Result.success(List.copyOf(documents));
  }

  private static TreatmentCategory categoryOf(String code) {
    for (TreatmentCategory category : TreatmentCategory.values()) {
      if (category.name().equals(code)) {
        return category;
      }
    }
    return null;
  }
}
