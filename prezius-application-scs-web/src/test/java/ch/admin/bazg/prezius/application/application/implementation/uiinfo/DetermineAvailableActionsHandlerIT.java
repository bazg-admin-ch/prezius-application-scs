package ch.admin.bazg.prezius.application.application.implementation.uiinfo;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.in.usecase.DetermineAvailableActionsUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.domainservice.transition.TransitionGuard;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.OtherAction;
import ch.admin.bazg.prezius.application.domain.valueobject.StatusChangeAction;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineAvailableActionsHandlerIT extends ITBase {

    private static final LicenceType LICENCE_TYPE = LicenceType.ASSAYER_LICENCE;
    private static final String BUSINESS_PARTNER_ID = "10001234";
    private BusinessPartner storedBusinessPartner;

    @Autowired
    private final DetermineAvailableActionsHandler handlerUnderTest;

    @BeforeEach
    void setup() {
        this.storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("10001234")));
    }

    // ===== FULL flow tests =====

    @Test
    void fullFlow_draftAsBp_returnSubmitAndOtherActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.SUBMIT, ApplicationStatus.SUBMITTED, true, null));
        assertThat(output.otherActionItems()).hasSize(2);
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS),
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.DELETE_APPLICATION));
    }

    @Test
    void fullFlow_draftAsEmployee_returnEmptyActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_submittedAsEmployee_returnThreeStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.SUBMITTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(3);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.REQUEST_REVISION, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.ACCEPT, ApplicationStatus.AWAITING_CUSTOMER_ACTION, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.CANCEL, ApplicationStatus.CANCELLED, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_customerReviewRequestedAsBp_returnEnabledSubmit() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.SUBMIT, ApplicationStatus.SUBMITTED, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_awaitingCustomerActionAsEmployee_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_awaitingCustomerActionAsBp_returnCompleteCustomerActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.COMPLETE_CUSTOMER_ACTIONS, ApplicationStatus.AWAITING_PAYMENT, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_awaitingPaymentAsBp_returnDisabledCompleteCustomerActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.AWAITING_PAYMENT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.COMPLETE_CUSTOMER_ACTIONS, ApplicationStatus.READY_FOR_APPROVAL, false, TransitionGuard.ViolatedReasonType.INVOICE_NOT_PAID));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_readyForApprovalAsEmployee_returnThreeStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.READY_FOR_APPROVAL)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(3);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.REQUEST_REVISION, ApplicationStatus.FINAL_REWORK_REQUESTED, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.APPROVE, ApplicationStatus.APPROVED, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.CANCEL, ApplicationStatus.CANCELLED, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void fullFlow_approvedAsEmployee_returnNoStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.APPROVED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID,
                                                                                                    List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    // ===== DELETION flow tests =====

    @Test
    void deletionFlow_draftAsBp_returnSubmitForApprovalAndDeleteApplication() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.SUBMIT_FOR_APPROVAL, ApplicationStatus.READY_FOR_APPROVAL, true, null));
        assertThat(output.otherActionItems()).hasSize(1);
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.DELETE_APPLICATION));
    }

    @Test
    void deletionFlow_draftAsEmployee_returnEmptyActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).isEmpty();
    }

    @Test
    void deletionFlow_readyForApprovalAsEmployee_returnApproveAndCancel() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.READY_FOR_APPROVAL)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(2);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.APPROVE, ApplicationStatus.APPROVED, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.CANCEL, ApplicationStatus.CANCELLED, true, null));
    }

    @Test
    void deletionFlow_readyForApprovalAsBp_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.READY_FOR_APPROVAL)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
    }

    @Test
    void deletionFlow_noRequestRevisionInAnyStatus() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.READY_FOR_APPROVAL)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems())
                .isNotEmpty()
                .extracting(DetermineAvailableActionsUseCase.StatusChangeActionItem::key)
                .doesNotContain(StatusChangeAction.REQUEST_REVISION);
    }

    // ===== SHORT flow tests =====

    @Test
    void shortFlow_draftAsBpWithDocuments_returnEnabledSubmit() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.SUBMIT, ApplicationStatus.SUBMITTED, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS),
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.DELETE_APPLICATION));
    }

    @Test
    void shortFlow_draftAsEmployee_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void shortFlow_submittedAsEmployee_returnAcceptRequestRevisionAndCancel() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.SUBMITTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(3);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.ACCEPT, ApplicationStatus.AWAITING_PAYMENT, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.REQUEST_REVISION, ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, true, null),
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.CANCEL, ApplicationStatus.CANCELLED, true, null));
    }

    @Test
    void shortFlow_submittedAsBp_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.SUBMITTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
    }

    @Test
    void shortFlow_customerReviewRequestedAsBpWithDocuments_returnEnabledSubmit() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).hasSize(1);
        assertThat(output.statusChangeActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.StatusChangeActionItem(StatusChangeAction.SUBMIT, ApplicationStatus.SUBMITTED, true, null));
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }

    @Test
    void shortFlow_customerReviewRequestedAsEmployee_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
    }

    @Test
    void shortFlow_awaitingPaymentAsEmployee_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.AWAITING_PAYMENT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
    }

    @Test
    void shortFlow_awaitingPaymentAsBp_returnEmptyStatusActions() {
        final var application = storageHelper.store(ApplicationGenerator.generate(builder -> builder
                .applicationType(ApplicationType.RENEWAL)
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(storedBusinessPartner)
                .status(ApplicationStatus.AWAITING_PAYMENT)));
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(application.getId(), ActorType.BUSINESS_PARTNER, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final var output = handlerUnderTest.process(input);

        assertThat(output.statusChangeActionItems()).isEmpty();
        assertThat(output.otherActionItems()).containsExactlyInAnyOrder(
                new DetermineAvailableActionsUseCase.OtherActionItem(OtherAction.EDIT_DOCUMENTS));
    }
}
