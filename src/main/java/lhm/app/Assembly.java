package lhm.app;

import java.time.Clock;
import lhm.clinicaldata.InMemoryHistoryStore;
import lhm.clinicaldata.InMemoryInitiationStore;
import lhm.common.SequentialIdSource;
import lhm.external.SimulatedEdms;
import lhm.external.SimulatedInsurer;
import lhm.treatment.InitiationOperations;

/**
 * The assembled components of A1 Composition A, kept together so the demonstration and the
 * tests can load data into the stores and script the external systems.
 *
 * @param operations the Treatment Management component's provided interface
 * @param store the Clinical Data initiation store
 * @param historyStore the Clinical Data history store
 * @param edms the external EDMS stand-in
 * @param insurer the external insurer stand-in
 * @param ids the identifier source shared by all components
 * @param clock the time source shared by all components
 */
public record Assembly(InitiationOperations operations, InMemoryInitiationStore store,
    InMemoryHistoryStore historyStore, SimulatedEdms edms, SimulatedInsurer insurer,
    SequentialIdSource ids, Clock clock) {
}
