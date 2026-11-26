-- Main success scenario of UC01 for an insured patient (A1 steps 1-14, 12.1-12.2).
-- The same people, policy and amounts are used by the Java seed data.
@== building the seed state through the domain operations ==
!create amira : Patient
!set amira.patientId := 'P-1001'
!set amira.details := Tuple{familyName = 'Hassan', givenName = 'Amira', dateOfBirth = 19880412, contact = 'amira.hassan@example.com'}
!create sarah : Practitioner
!set sarah.practitionerId := 'PR-01'
!set sarah.displayName := 'Dr Sarah Patel'
!create james : Practitioner
!set james.practitionerId := 'PR-02'
!set james.displayName := 'Dr James Lee'
!create thames : Insurer
!set thames.insurerId := 'INS-1'
!set thames.name := 'Thames Health Insurance'
!create pol : InsurancePolicy
!set pol.policyId := 'POL-5001'
!set pol.policyNumber := 'THI-778812'
!set pol.validUntil := 20271231
!insert (pol, thames) into Provides
!insert (amira, pol) into Holds
@-- steps 1-3: online request, patient, request and course recorded
!create req : AppointmentRequest
!set req.requestId := 'REQ-0001'
!set req.receivedAt := 20261120
!set req.channel := RequestChannel::ONLINE
!insert (amira, req) into Identifies
!create course : TreatmentCourse
!set course.courseId := 'C-0001'
!set course.begunAt := 20261120
!set course.revision := 0
!insert (amira, course) into Receives
!insert (req, course) into Initiates
@-- steps 4-5: contact practitioner allocated
!course.allocateContact(sarah)
@-- steps 6-8: history assembled and printed (one gap carried as a limitation)
!create snap : HistorySnapshot
!set snap.snapshotId := 'S-0001'
!set snap.assembledAt := 20261121
!set snap.limitations := 'No EDMS documents before 2019'
!set snap.entries := Sequence{'2021 Consultation: asthma review', '2023 Vaccination: influenza'}
!set snap.documents := Sequence{'2022 Clinic letter (PDF)'}
!insert (amira, snap) into Concerns
@-- steps 9-10: review of the received printed copy
!create rev : HistoryReview
!set rev.reviewId := 'R-0001'
!set rev.recordedAt := 20261121
!set rev.findings := 'Penicillin allergy noted in 2022 letter'
!set rev.limitations := 'Records before 2019 not available'
!set rev.printedCopyReceived := true
!insert (rev, snap) into ReviewedSnapshot
!insert (rev, sarah) into ReviewedBy
!course.recordReview(rev)
@-- steps 11-12: estimate saved (extension point)
!create est1 : CostEstimate
!set est1.estimateId := 'E-0001'
!set est1.recordedAt := 20261122
!set est1.proposedServices := 'Consultation, allergy panel, 2 follow-up check-ups'
!set est1.amount := 1250.00
!insert (sarah, est1) into PreparedBy
!course.addEstimate(est1)
@-- 12.1-12.2: insurer approves with a surcharge
!create dec1 : InsuranceDecision
!set dec1.decisionId := 'D-0001'
!set dec1.status := DecisionStatus::APPROVED
!set dec1.surcharge := 75.00
!set dec1.decidedAt := 20261122
!insert (dec1, pol) into MadeUnder
!course.recordInsuranceDecision(dec1)
@-- steps 13-14: patient agrees, insured
!create agr : EstimateAgreement
!set agr.agreementId := 'A-0001'
!set agr.recordedAt := 20261122
!set agr.funding := FundingSource::INSURED
!insert (amira, agr) into AgreedBy
!insert (sarah, agr) into RecordedBy
!course.recordAgreement(agr)
@== checks on the seed state ==
check
?course.isInitiationSatisfied()
?course.estimates->size()
?course.currentEstimate.decision.status
?amira.treatmentCourse.currentEstimate.agreement.funding
