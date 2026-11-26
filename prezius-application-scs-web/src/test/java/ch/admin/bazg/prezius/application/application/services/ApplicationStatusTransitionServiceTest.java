package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationStatusHistoryPort;
import ch.admin.bazg.prezius.application.domain.exception.StatusChangeTransitionGuardNotFulFilledException;
import ch.admin.bazg.prezius.application.domain.exception.StatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.properties.StateGraphProperties;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static java.time.Instant.now;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationStatusTransitionServiceTest {

    @Mock
    private StateGraphProperties stateGraphProperties;
    @Mock
    private StoreApplicationStatusHistoryPort storeApplicationStatusHistoryPort;
    @InjectMocks
    private ApplicationStatusTransitionService serviceUnderTest;

    @Test
    void performTransition_whenStatusDraftAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.DRAFT)
                                                                      .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true)))
                                                             );

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER, "my reason");


        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isEqualTo("my reason");

    }

    @Test
    void performTransition_whenStatusDraftAndDocumentsForDifferentDocumentGateMissing_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.DRAFT)
                                                                      .documentStatusTrackers(Set.of(
                                                                              createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true),
                                                                              createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, false)))
                                                             );

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusDraftAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.DRAFT));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void performTransition_whenStatusDraftAndDocumentsMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.DRAFT)
                                                                      .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, false)))
                                                             );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void performTransition_whenStatusDraftAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.DRAFT)
                                                                      .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true)))
                                                             );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void performTransition_whenStatusCustomerReviewRequestedAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true)))
        );

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusCustomerReviewRequestedAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true)))
        );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
    }

    @Test
    void performTransition_whenStatusCustomerReviewRequestedAndDocumentsMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)).thenReturn( List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.ADDITIONAL_DOCUMENT, DocumentGate.SUBMISSION, false)))
        );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
    }

    @Test
    void performTransition_whenStatusCustomerReviewRequestedAndUnrelatedDocumentGateMissing_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)
                .documentStatusTrackers(Set.of(
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, true),
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, false)))
        );

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.BUSINESS_PARTNER);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusCustomerReviewRequestedAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)).thenReturn(List.of(ApplicationStatus.SUBMITTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
    }

    @Test
    void performTransition_whenStatusSubmittedAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.SUBMITTED)).thenReturn(List.of(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED));

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ActorType.EMPLOYEE_EMK);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusSubmittedAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.SUBMITTED)).thenReturn(List.of(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void performTransition_whenStatusSubmittedAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.SUBMITTED)).thenReturn(List.of(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusTransitionNotAllowedException.class);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void performTransition_whenStatusAwaitingCustomerActionAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.AWAITING_PAYMENT));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true)))
        );

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.AWAITING_PAYMENT, ActorType.BUSINESS_PARTNER);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusAwaitingCustomerActionAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.AWAITING_PAYMENT));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true)))
        );
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.AWAITING_PAYMENT, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
    }

    @Test
    void performTransition_whenStatusAwaitingCustomerActionAndDocumentsMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.AWAITING_PAYMENT));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, false)))
        );
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.AWAITING_PAYMENT, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
    }

    @Test
    void performTransition_whenStatusAwaitingCustomerActionAndSubmissionDocumentGateMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.AWAITING_PAYMENT));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .documentStatusTrackers(Set.of(
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true),
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, false)))
        );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.AWAITING_PAYMENT, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
    }

    @Test
    void performTransition_whenStatusAwaitingCustomerActionAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.AWAITING_PAYMENT));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
    }

    @Test
    void performTransition_whenStatusAwaitingPaymentAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT).paidAt(now()));

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.SYSTEM);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusAwaitingPaymentAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT));
        application.markPaid(now());
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
    }

    @Test
    void performTransition_whenStatusAwaitingPaymentAndInvoiceNotPaid_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.SYSTEM))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
    }

    @Test
    void performTransition_whenStatusAwaitingPaymentAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.SYSTEM))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
    }

    @Test
    void performTransition_whenStatusReadyForApprovalAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.READY_FOR_APPROVAL)).thenReturn(List.of(ApplicationStatus.FINAL_REWORK_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.READY_FOR_APPROVAL));

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.FINAL_REWORK_REQUESTED, ActorType.EMPLOYEE_EMK);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusReadyForApprovalAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.READY_FOR_APPROVAL)).thenReturn(List.of(ApplicationStatus.FINAL_REWORK_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.READY_FOR_APPROVAL));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.FINAL_REWORK_REQUESTED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
    }

    @Test
    void performTransition_whenStatusReadyForApprovalAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.READY_FOR_APPROVAL)).thenReturn(List.of(ApplicationStatus.FINAL_REWORK_REQUESTED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.READY_FOR_APPROVAL));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.SUBMITTED, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
    }

    @Test
    void performTransition_whenStatusFinalReworkRequestedAndConditionsFulfilled_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.FINAL_REWORK_REQUESTED)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.FINAL_REWORK_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true)))
        );
        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.BUSINESS_PARTNER);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.READY_FOR_APPROVAL);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenStatusFinalReworkRequestedAndWrongActorType_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.FINAL_REWORK_REQUESTED)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.FINAL_REWORK_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true)))
        );
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
    }

    @Test
    void performTransition_whenStatusFinalReworkRequestedAndDocumentsMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.FINAL_REWORK_REQUESTED)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.FINAL_REWORK_REQUESTED)
                .documentStatusTrackers(Set.of(createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, false)))
        );
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
    }

    @Test
    void performTransition_whenStatusFinalReworkRequestedAndSubmissionDocumentGateMissing_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.FINAL_REWORK_REQUESTED)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.FINAL_REWORK_REQUESTED)
                .documentStatusTrackers(Set.of(
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.APPROVAL, true),
                        createDocumentStatusTracker(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION, false)))
        );

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.READY_FOR_APPROVAL, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
    }

    @Test
    void performTransition_whenStatusFinalReworkRequestedAndTargetStatusNotInTransitionGraph_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.FINAL_REWORK_REQUESTED)).thenReturn(List.of(ApplicationStatus.READY_FOR_APPROVAL));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.FINAL_REWORK_REQUESTED));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.APPROVED, ActorType.BUSINESS_PARTNER))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.FINAL_REWORK_REQUESTED);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"APPROVED"})
    void performTransition_whenStatusApprovedAndAnyTarget_thenThrow(final ApplicationStatus target) {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.APPROVED)).thenReturn( List.of());
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.APPROVED));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, target, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"CANCELLED"})
    void performTransition_whenStatusCancelledAndAnyTarget_thenThrow(final ApplicationStatus target) {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.CANCELLED)).thenReturn(List.of());
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.CANCELLED));
        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, target, ActorType.EMPLOYEE_EMK))
                .isInstanceOf(StatusTransitionNotAllowedException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
    }

    @Test
    void performTransition_whenAwaitingCustomerActionToCancelled_andInvoiceNotPaid_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn(List.of(ApplicationStatus.CANCELLED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION).paidAt(null));

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CANCELLED, ActorType.SYSTEM);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenAwaitingCustomerActionToCancelled_andInvoicePaid_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_CUSTOMER_ACTION)).thenReturn( List.of(ApplicationStatus.CANCELLED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_CUSTOMER_ACTION).paidAt(Instant.now()));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CANCELLED, ActorType.SYSTEM))
            .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_CUSTOMER_ACTION);
    }

    @Test
    void performTransition_whenAwaitingPaymentToCancelled_andInvoiceNotPaid_thenTransitionSuccessful() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.CANCELLED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT).paidAt(null));

        serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CANCELLED, ActorType.SYSTEM);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.CANCELLED);
        final var argumentCaptor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(storeApplicationStatusHistoryPort).store(argumentCaptor.capture());
        assertThat(argumentCaptor.getValue().getApplication()).isEqualTo(application);
        assertThat(argumentCaptor.getValue().getComment()).isNull();
    }

    @Test
    void performTransition_whenAwaitingPaymentToCancelled_andInvoicePaid_thenThrow() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.AWAITING_PAYMENT)).thenReturn(List.of(ApplicationStatus.CANCELLED));
        final var application = ApplicationGenerator.generate(a -> a.status(ApplicationStatus.AWAITING_PAYMENT).paidAt(Instant.now()));

        assertThatThrownBy(() -> serviceUnderTest.performAndRecordTransition(application, ApplicationStatus.CANCELLED, ActorType.SYSTEM))
            .isInstanceOf(StatusChangeTransitionGuardNotFulFilledException.class);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.AWAITING_PAYMENT);
    }

    @Test
    void getAvailableTargetStatus_whenCalled_thenReturnFromStateGraphProperties() {
        when(stateGraphProperties.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT)).thenReturn(List.of(ApplicationStatus.SUBMITTED, ApplicationStatus.CANCELLED));

        final var result = serviceUnderTest.getAvailableTargetStatus(ApplicationFlowType.FULL, ApplicationStatus.DRAFT);

        assertThat(result).containsExactlyInAnyOrder(ApplicationStatus.SUBMITTED, ApplicationStatus.CANCELLED);
    }

    @Test
    void getMainTargetStatus_whenMainTargetStatusExist_thenReturnIt() {
        final StateGraphProperties.Transitions submittedTransitions = new StateGraphProperties.Transitions(
                ApplicationStatus.AWAITING_PAYMENT, List.of());
        final StateGraphProperties localStateGraphProperties = new StateGraphProperties(
                Map.of(
                        ApplicationFlowType.SHORT, new StateGraphProperties.WorkflowProperties(Map.of(ApplicationStatus.SUBMITTED, submittedTransitions))
                      )
        );
        final var service = new ApplicationStatusTransitionService(localStateGraphProperties, storeApplicationStatusHistoryPort);

        final var result = service.getMainTargetStatus(ApplicationFlowType.SHORT, ApplicationStatus.SUBMITTED);

        assertThat(result)
                .isNotEmpty()
                .contains(ApplicationStatus.AWAITING_PAYMENT);

    }

    @Test
    void getMainTargetStatus_whenMainTargetStatusExist_thenReturnEmpty() {
        final StateGraphProperties.Transitions submittedTransitions = new StateGraphProperties.Transitions(
                ApplicationStatus.AWAITING_PAYMENT, List.of());
        final StateGraphProperties localStateGraphProperties = new StateGraphProperties(
                Map.of(
                        ApplicationFlowType.SHORT, new StateGraphProperties.WorkflowProperties(Map.of(ApplicationStatus.SUBMITTED, submittedTransitions))
                      )
        );
        final var service = new ApplicationStatusTransitionService(localStateGraphProperties, storeApplicationStatusHistoryPort);

        final var result = service.getMainTargetStatus(ApplicationFlowType.SHORT, ApplicationStatus.DRAFT);

        assertThat(result).isEmpty();
    }


    // HELPERS
    private static DocumentStatusTracker createDocumentStatusTracker(final DocumentType documentType, final DocumentGate documentGate, final boolean isCompleted) {
        final var tracker = DocumentStatusTracker.createNew(null, documentType, documentGate);
        if (isCompleted) {
            tracker.trackNewUpload(UUID.randomUUID());
        }
        return tracker;
    }


}