package lhm.app;

import java.time.Clock;
import java.util.function.UnaryOperator;
import lhm.clinicaldata.InMemoryHistoryStore;
import lhm.clinicaldata.InMemoryInitiationStore;
import lhm.clinicaldata.InitiationStore;
import lhm.common.SequentialIdSource;
import lhm.domain.Practitioner;
import lhm.domain.TreatmentCourse;
import lhm.edms.EDMSDocumentSource;
import lhm.external.SimulatedEdms;
import lhm.external.SimulatedInsurer;
import lhm.history.CategoryIntervalHistoryReport;
import lhm.history.HistoryService;
import lhm.insurance.InsuranceManagement;
import lhm.print.HistoryPrinter;
import lhm.staffaccess.RoleBasedAccessPolicy;
import lhm.treatment.LHMPracticeManagementSystem;

/**
 * The composition root: wires the components as A1 Composition A (hierarchical composition,
 * each required interface plugged into a separate provider). This is the only class that knows
 * every concrete implementation; everything else depends on interfaces.
 */
public final class LhmSystemFactory {

  /** Seed identifiers below this number belong to existing patients. */
  static final int FIRST_NEW_PATIENT_AFTER = 1000;

  private LhmSystemFactory() {
  }

  /**
   * Builds the system with the given printer.
   *
   * @param clock the time source
   * @param printer the Bridge implementor to print with (local or network)
   * @return the assembled system
   */
  public static Assembly compositionA(Clock clock, HistoryPrinter printer) {
    return compositionA(clock, printer, UnaryOperator.identity());
  }

  /**
   * Builds the system, letting a caller wrap the initiation store (used by tests to simulate a
   * concurrent session or a lost connection).
   *
   * @param clock the time source
   * @param printer the Bridge implementor
   * @param storeWrapper a decorator for the initiation store
   * @return the assembled system
   */
  public static Assembly compositionA(Clock clock, HistoryPrinter printer,
      UnaryOperator<InitiationStore> storeWrapper) {
    SequentialIdSource ids = new SequentialIdSource();
    ids.startAfter("P", FIRST_NEW_PATIENT_AFTER);
    InMemoryInitiationStore baseStore = new InMemoryInitiationStore();
    InitiationStore store = storeWrapper.apply(baseStore);
    InMemoryHistoryStore historyStore = new InMemoryHistoryStore();
    SimulatedEdms edms = new SimulatedEdms();
    SimulatedInsurer insurer = new SimulatedInsurer(clock);

    HistoryService history = new HistoryService(historyStore, new EDMSDocumentSource(edms),
        new CategoryIntervalHistoryReport(printer), clock, ids);
    RoleBasedAccessPolicy access = new RoleBasedAccessPolicy(course -> store.loadCourse(course)
        .flatMap(TreatmentCourse::contactPractitioner).map(Practitioner::id));
    InsuranceManagement insurance = new InsuranceManagement(insurer, clock, ids);
    LHMPracticeManagementSystem system = new LHMPracticeManagementSystem(store, historyStore,
        history, access, insurance, clock, ids);
    return new Assembly(system, baseStore, historyStore, edms, insurer, ids, clock);
  }
}
