package ch.admin.bazg.prezius.application.application.implementation.lifecycle.createapplication;

import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.InvalidMarkImageSourceException;
import ch.admin.bazg.prezius.application.domain.exception.RegistrationReferenceNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationFlowType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.application.domain.valueobject.startoption.StartBlockerType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class CreateApplicationHandlerIT extends ITBase {

    private final CreateApplicationHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenBusinessPartnerDoesNotExist_thenThrowException() {
        assertThrows(BusinessPartnerNotFoundException.class, () -> handlerUnderTest.processNewRegistration("notExisting", MarkType.RESPONSIBILITY_MARK, "Watches", null,  null, null));
    }

    @Nested
    class NewRegistration {

        @Test
        void whenResponsibilityMark_thenCreateApplicationAndPublishEvent() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), MarkType.RESPONSIBILITY_MARK, "MyBusiness", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getId()).isEqualTo(createdId);
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
            assertThat(foundApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
            assertThat(foundApplication.getBusinessId()).isNotNull().matches("\\d{6}-PMAP-00-\\d{6}");
            assertThat(foundApplication.getCreatedAt()).isNotNull();
            assertThat(foundApplication.getModifiedAt()).isNotNull();
            assertThat(foundApplication.getBusinessPartner().getId()).isEqualTo(storedBusinessPartner.getId());
            assertThat(foundApplication.getBusinessActivity()).isEqualTo("MyBusiness");
            assertThat(foundApplication.getMarkImageSourceType()).isEqualTo(MarkImageSourceType.UPLOAD);
            assertThat(foundApplication.getMarkImageSourceRegistration()).isNull();
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.FULL);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(argThat(application -> createdId.equals(application.getId())));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .hasSize(3)
                    .allSatisfy(documentStatusTracker -> {
                        assertThat(documentStatusTracker.getApplication().getId()).isEqualTo(createdId);
                        assertThat(documentStatusTracker.isFulfilled()).isFalse();
                    })
                    .anySatisfy(tracker -> {
                        assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
                        assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                    })
                    .anySatisfy(tracker -> {
                        assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.MARK_IMAGE);
                        assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                    })
                    .anySatisfy(tracker -> {
                        assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.PHYSICAL_MARK_IMAGE);
                        assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.APPROVAL);
                    });
        }

        @Test
        void whenPurchaseRegistration_thenCreateShortFlowApplicationWithCommercialRegisterExtractTracker() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.PURCHASE_REGISTRATION, "MyBusiness", null, null, null);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_REGISTRATION);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .singleElement()
                    .satisfies(tracker -> {
                        assertThat(tracker.getApplication().getId()).isEqualTo(createdId);
                        assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
                        assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                        assertThat(tracker.isFulfilled()).isFalse();
                    });
        }

        @Test
        void whenPurchaseLicence_thenCreateShortFlowApplicationWithApplicationFormTrackers() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.PURCHASE_LICENCE, "MyBusiness", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_LICENCE);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .hasSize(2)
                    .allSatisfy(tracker -> {
                        assertThat(tracker.getApplication().getId()).isEqualTo(createdId);
                        assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                        assertThat(tracker.isFulfilled()).isFalse();
                    })
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM);
        }

        @Test
        void whenAdditionalLicenceForTradingInBankingWithoutAssayerLicence_thenCreateShortFlowApplicationWithNullRequiredRegistrationId() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, "MyBusiness", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
            assertThat(foundApplication.getRequiredRegistrationId()).isNull();

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM);
        }

        @Test
        void whenAdditionalLicenceForTradingInBankingWithExistingAssayerLicence_thenLinkToAssayerLicenceRegistration() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));
            final var requiredAssayerLicence = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.ASSAYER_LICENCE)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, "MyBusiness", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRequiredRegistrationId()).isEqualTo(requiredAssayerLicence.getRegistrationId());
        }

        @Test
        void whenIndividualMeltersMarkWithExistingLicence_thenLinkToLicenceRegistrationAndCreateMarkImageTrackers() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            final var requiredIndividualMelterLicence = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.INDIVIDUAL_MELTERS_LICENCE)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), MarkType.INDIVIDUAL_MELTERS_MARK, "WatchMaker", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getId()).isEqualTo(createdId);
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(MarkType.INDIVIDUAL_MELTERS_MARK);
            assertThat(foundApplication.getRequiredRegistrationId()).isEqualTo(requiredIndividualMelterLicence.getRegistrationId());
            assertThat(foundApplication.getMarkImageSourceRegistration()).isNull();
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .satisfiesExactlyInAnyOrder(
                            tracker -> {
                                assertThat(tracker.getApplication().getId()).isEqualTo(createdId);
                                assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.MARK_IMAGE);
                                assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                                assertThat(tracker.isFulfilled()).isFalse();
                            },
                            tracker -> {
                                assertThat(tracker.getApplication().getId()).isEqualTo(createdId);
                                assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
                                assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
                                assertThat(tracker.isFulfilled()).isFalse();
                            },
                            tracker -> {
                                assertThat(tracker.getApplication().getId()).isEqualTo(createdId);
                                assertThat(tracker.getDocumentType()).isEqualTo(DocumentType.PHYSICAL_MARK_IMAGE);
                                assertThat(tracker.getDocumentGate()).isEqualTo(DocumentGate.APPROVAL);
                                assertThat(tracker.isFulfilled()).isFalse();
                            });
        }

        @Test
        void whenMeltersLicenceWithoutExistingRegistration_thenCreateApplicationWithPendingAuditStatusAndThreeDocumentTrackers() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.MELTERS_LICENCE, "Goldschmied", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.MARK_IMAGE, DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM, DocumentType.PHYSICAL_MARK_IMAGE);
        }

        @Test
        void whenMeltersMarkWithExistingMeltersLicence_thenCreateApplicationWithNotNeededAuditStatusAndLinkToLicenceRegistration() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));
            final var requiredMeltersLicence = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.MELTERS_LICENCE)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), MarkType.MELTERS_MARK, "Goldschmied", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
            assertThat(foundApplication.getRequiredRegistrationId()).isEqualTo(requiredMeltersLicence.getRegistrationId());
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.NOT_NEEDED);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.MARK_IMAGE, DocumentType.PHYSICAL_MARK_IMAGE);
        }

        @Test
        void whenAssayerLicenceWithoutExistingRegistration_thenCreateApplicationWithPendingAuditStatusAndThreeDocumentTrackers() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.ASSAYER_LICENCE, "Handelsprüfer", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.ASSAYER_LICENCE);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.PENDING);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.MARK_IMAGE, DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM, DocumentType.PHYSICAL_MARK_IMAGE);
        }

        @Test
        void whenAssayersMarkWithExistingAssayerLicence_thenCreateApplicationWithNotNeededAuditStatusAndLinkToLicenceRegistration() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632563")));
            final var requiredAssayerLicence = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.ASSAYER_LICENCE)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), MarkType.ASSAYERS_MARK, "Handelsprüfer", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(MarkType.ASSAYERS_MARK);
            assertThat(foundApplication.getRequiredRegistrationId()).isEqualTo(requiredAssayerLicence.getRegistrationId());
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.NOT_NEEDED);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.MARK_IMAGE, DocumentType.PHYSICAL_MARK_IMAGE);
        }

        @ParameterizedTest(name = "when detailType = {0}, then create application = {1}, blocker = {2}")
        @MethodSource("applicationStartDetailTypeArguments")
        void testIfApplicationCanBeStarted(final RegistrationDetailType registrationDetailType,
                                           final boolean expectedCanApplicationBeCreated,
                                           final StartBlockerType expectedStartBlockerType) {
            final String businessPartnerId = "2632563";
            final UUID markImageSourceRegistrationId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(markImageSourceRegistrationId)
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.MELTERS_LICENCE)));
            final var validSourceType = List.of(AgreementType.AGREEMENT_TYPE_TWO, AgreementType.AGREEMENT_TYPE_ONE, LicenceType.PURCHASE_REGISTRATION).contains(registrationDetailType)
                    ? null
                    : MarkImageSourceType.UPLOAD;

            if (expectedCanApplicationBeCreated) {
                final var createdId = handlerUnderTest.processNewRegistration(businessPartnerId, registrationDetailType, "UNKNOWN", null, null, validSourceType);
                final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
                assertThat(foundApplication.getId()).isEqualTo(createdId);
            } else {
                final var thrownException = assertThrows(ApplicationCreationRequirementsNotMetException.class,
                        () -> handlerUnderTest.processNewRegistration(businessPartnerId, registrationDetailType, "UNKNOWN", null, null, validSourceType));
                assertThat(thrownException.getMessage()).contains(expectedStartBlockerType.name());
            }
        }

        @Test
        void whenOnlyInactiveMeltersLicenceExists_thenApplicationCanBeStarted() {
            final String businessPartnerId = "2632564";
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(LicenceType.MELTERS_LICENCE)
                    .active(false)));

            final var createdId = handlerUnderTest.processNewRegistration(businessPartnerId, LicenceType.MELTERS_LICENCE, "UNKNOWN", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getId()).isEqualTo(createdId);
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
        }

        @Test
        void whenMultipleRegistrationsCreated_thenSetUniqueBusinessId() {
            final String businessPartnerId = "2632563";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));

            final var createdApplicationId1 = handlerUnderTest.processNewRegistration(businessPartnerId, MarkType.RESPONSIBILITY_MARK, "UNKNOWN", null, null, MarkImageSourceType.UPLOAD);
            final var createdApplicationId2 = handlerUnderTest.processNewRegistration(businessPartnerId, MarkType.RESPONSIBILITY_MARK, "UNKNOWN", null, null, MarkImageSourceType.UPLOAD);
            final var createdApplicationId3 = handlerUnderTest.processNewRegistration(businessPartnerId, MarkType.RESPONSIBILITY_MARK, "UNKNOWN", null, null, MarkImageSourceType.UPLOAD);

            final var foundApplication1 = applicationRepository.findById(createdApplicationId1).orElseThrow();
            final var foundApplication2 = applicationRepository.findById(createdApplicationId2).orElseThrow();
            final var foundApplication3 = applicationRepository.findById(createdApplicationId3).orElseThrow();

            assertThat(foundApplication1.getBusinessId()).isNotEqualTo(foundApplication2.getBusinessId());
            assertThat(foundApplication1.getBusinessId()).isNotEqualTo(foundApplication3.getBusinessId());
            assertThat(foundApplication2.getBusinessId()).isNotEqualTo(foundApplication3.getBusinessId());
        }

        @ParameterizedTest(name = "when {0} - then throw exception")
        @MethodSource("invalidNewRegistrationInputArguments")
        void whenInvalidInput_thenThrowException(
                final String scenario,
                final String businessPartnerIdInput,
                final RegistrationDetailType registrationDetailTypeInput,
                final String businessActivityInput) {

            assertThrows(ConstraintViolationException.class,
                         () -> handlerUnderTest.processNewRegistration(businessPartnerIdInput, registrationDetailTypeInput, businessActivityInput, null, null, null));
        }

        private static Stream<Arguments> invalidNewRegistrationInputArguments() {
            return Stream.of(
                    Arguments.of("businessPartner missing", null, MarkType.RESPONSIBILITY_MARK, "businessActivity"),
                    Arguments.of("businessPartner missing", "", MarkType.RESPONSIBILITY_MARK, "businessActivity"),
                    Arguments.of("registrationDetailType missing", "bpId", null, "businessActivity")
            );
        }

        private static Stream<Arguments> applicationStartDetailTypeArguments() {
            return Stream.of(
                    Arguments.of(MarkType.RESPONSIBILITY_MARK, true, null),
                    Arguments.of(MarkType.COLLECTIVE_RESPONSIBILITY_MARK, true, null),
                    Arguments.of(MarkType.MELTERS_MARK, true, null),
                    Arguments.of(MarkType.INDIVIDUAL_MELTERS_MARK, false, StartBlockerType.MISSING_REQUIRED_REGISTRATION),
                    Arguments.of(MarkType.ASSAYERS_MARK, false, StartBlockerType.MISSING_REQUIRED_REGISTRATION),
                    Arguments.of(LicenceType.MELTERS_LICENCE, false, StartBlockerType.ALREADY_REGISTERED),
                    Arguments.of(LicenceType.INDIVIDUAL_MELTERS_LICENCE, true, null),
                    Arguments.of(LicenceType.ASSAYER_LICENCE, true, null),
                    Arguments.of(LicenceType.PURCHASE_LICENCE, true, null),
                    Arguments.of(LicenceType.PURCHASE_REGISTRATION, true, null),
                    Arguments.of(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, true, null),
                    Arguments.of(AgreementType.AGREEMENT_TYPE_ONE, true, null),
                    Arguments.of(AgreementType.AGREEMENT_TYPE_TWO, true, null)
                            );
        }
    }

    @Nested
    class NewRegistrationWithMarkImageSource {

        @Test
        void whenValidMarkImageSource_thenCreateApplicationWithSourceRegistration() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            final var markImageSourceResponsibilityMark = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(UUID.randomUUID())
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceResponsibilityMark.getRegistrationId(), MarkImageSourceType.FROM_EXISTING_REGISTRATION);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.INDIVIDUAL_MELTERS_LICENCE);
            assertThat(foundApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
            assertThat(foundApplication.getMarkImageSourceType()).isEqualTo(MarkImageSourceType.FROM_EXISTING_REGISTRATION);
            assertThat(foundApplication.getMarkImageSourceRegistration().getRegistrationId()).isEqualTo(markImageSourceResponsibilityMark.getRegistrationId());
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));
        }

        @Test
        void whenMarkImageFromExistingRegistration_thenDoNotRequireMarkImageButRequirePhysicalMarkImage() {
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            final var markImageSourceResponsibilityMark = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(UUID.randomUUID())
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));

            final var createdId = handlerUnderTest.processNewRegistration(storedBusinessPartner.getId(), LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceResponsibilityMark.getRegistrationId(), MarkImageSourceType.FROM_EXISTING_REGISTRATION);

            final var trackers = documentStatusTrackerJpaRepository.findAll().stream()
                    .filter(tracker -> tracker.getApplication().getId().equals(createdId))
                    .toList();
            assertThat(trackers).extracting(DocumentStatusTracker::getDocumentType)
                    .containsExactlyInAnyOrder(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentType.PHYSICAL_MARK_IMAGE);
        }

        @Test
        void whenMarkImageSourceRegistrationNotFound_thenThrowException() {
            final String businessPartnerId = "2632563";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            final var nonExistingRegistrationId = UUID.randomUUID();

            assertThrows(RegistrationReferenceNotFoundException.class,
                    () -> handlerUnderTest.processNewRegistration(businessPartnerId, MarkType.INDIVIDUAL_MELTERS_MARK, "Juwelier", null, nonExistingRegistrationId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

        @Test
        void whenDetailTypeDoesNotAllowFromExistingRegistration_thenThrowException() {
            final String businessPartnerId = "2632563";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            final var nonExistingRegistrationId = UUID.randomUUID();

            assertThrows(InvalidMarkImageSourceException.class,
                    () -> handlerUnderTest.processNewRegistration(businessPartnerId, MarkType.RESPONSIBILITY_MARK, "Juwelier", null, nonExistingRegistrationId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

        @Test
        void whenMarkImageSourceRegistrationBelongsToDifferentBusinessPartner_thenThrowException() {
            final var ownerBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            final var markImageSourceBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("other_bp")));
            final var requestingBusinessPartnerId = "1000567";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(requestingBusinessPartnerId)));
            final var markImageSourceResponsibilityMark = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(UUID.randomUUID())
                    .businessPartner(markImageSourceBusinessPartner)
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
            final var markImageSourceRegistrationId = markImageSourceResponsibilityMark.getRegistrationId();
            final var ownerBusinessPartnerId = ownerBusinessPartner.getId();

            assertThrows(InvalidMarkImageSourceException.class,
                    () -> handlerUnderTest.processNewRegistration(ownerBusinessPartnerId, LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceRegistrationId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

        @Test
        void whenMarkImageSourceRegistrationIsNotActive_thenThrowException() {
            final UUID markImageSourceRegistrationId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(markImageSourceRegistrationId)
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                    .active(false)));
            final var storedBusinessPartnerId = storedBusinessPartner.getId();

            assertThrows(InvalidMarkImageSourceException.class,
                    () -> handlerUnderTest.processNewRegistration(storedBusinessPartnerId, LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceRegistrationId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

        @Test
        void whenSourceRegistrationTypeIsNotResponsibilityMark_thenThrowException() {
            final UUID markImageSourceRegistrationId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(markImageSourceRegistrationId)
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)));
            final var storedBusinessPartnerId = storedBusinessPartner.getId();

            assertThrows(InvalidMarkImageSourceException.class,
                    () -> handlerUnderTest.processNewRegistration(storedBusinessPartnerId, LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceRegistrationId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

        @Test
        void whenSourceRegistrationAlreadyUsedAsMarkImageSource_thenThrowException() {
            final UUID markImageSourceResponsibilityMarkId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id("2632599")));
            final var markImageSourceResponsibilityMark = storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .registrationId(markImageSourceResponsibilityMarkId)
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
            // other existing INDIVIDUAL_MELTERS_MARK that uses given markImageSourceResponsibilityMark as markImageSource
            storageHelper.store(RegistrationReferenceGenerator.generate(r -> r
                    .businessPartner(storedBusinessPartner)
                    .registrationDetailType(MarkType.INDIVIDUAL_MELTERS_MARK)
                    .markImageSourceRegistration(markImageSourceResponsibilityMark)));
            final var storedBusinessPartnerId = storedBusinessPartner.getId();

            assertThrows(InvalidMarkImageSourceException.class,
                    () -> handlerUnderTest.processNewRegistration(storedBusinessPartnerId, LicenceType.INDIVIDUAL_MELTERS_LICENCE, "Juwelier", null, markImageSourceResponsibilityMarkId, MarkImageSourceType.FROM_EXISTING_REGISTRATION));
        }

    }

    @Nested
    class Renewal {

        @Test
        void whenValidRenewalForResponsibilityMark_thenCreateApplicationWithOneDocumentTracker() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, MarkType.RESPONSIBILITY_MARK, storedBusinessPartner);

            final var createdId = handlerUnderTest.processRenewal(businessPartnerId, "Juwelier", null, subjectRegistrationId);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);
            assertThat(foundApplication.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
            assertThat(foundApplication.getBusinessActivity()).isEqualTo("Juwelier");
            assertThat(foundApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
            assertThat(foundApplication.getMarkImageSourceRegistration()).isNull();
            assertThat(foundApplication.getMarkImageSourceType()).isNull();
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers).hasSize(1);
            assertThat(trackers.getFirst().getDocumentType()).isEqualTo(DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
            assertThat(trackers.getFirst().getDocumentGate()).isEqualTo(DocumentGate.SUBMISSION);
        }

        @Test
        void whenValidRenewalForPurchaseLicence_thenCreateApplicationWithApplicationFormTrackers() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, LicenceType.PURCHASE_LICENCE, storedBusinessPartner);

            final var createdId = handlerUnderTest.processRenewal(businessPartnerId, "Handel", null, subjectRegistrationId);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.PURCHASE_LICENCE);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.SHORT);

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM);
        }

        @Test
        void whenRenewalForAdditionalLicenceForTradingInBanking_thenThrowException() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING, storedBusinessPartner);

            assertThrows(RenewalNotAllowedForRegistrationDetailTypeException.class,
                    () -> handlerUnderTest.processRenewal(businessPartnerId, "Handel", null, subjectRegistrationId));

            assertThat(applicationRepository.findAll()).isEmpty();
        }

        @Test
        void whenValidRenewalForMeltersLicence_thenCreateApplicationWithPendingAuditStatusAndApplicationFormTrackers() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, LicenceType.MELTERS_LICENCE, storedBusinessPartner);

            final var createdId = handlerUnderTest.processRenewal(businessPartnerId, "Goldschmied", null, subjectRegistrationId);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(LicenceType.MELTERS_LICENCE);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.PENDING);

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers)
                    .extracting("documentType")
                    .containsExactlyInAnyOrder(DocumentType.APPLICATION_FORM, DocumentType.PROOFS_APPLICATION_FORM);
        }

        @ParameterizedTest(name = "when renewal for {0} - then throw exception")
        @MethodSource("notRenewableRegistrationDetailTypeArguments")
        void whenRenewalForNotRenewableRegistrationDetailType_thenThrowException(final RegistrationDetailType registrationDetailType) {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, registrationDetailType, storedBusinessPartner);

            assertThrows(RenewalNotAllowedForRegistrationDetailTypeException.class,
                    () -> handlerUnderTest.processRenewal(businessPartnerId, "Handel", null, subjectRegistrationId));

            assertThat(applicationRepository.findAll()).isEmpty();
        }

        private static Stream<Arguments> notRenewableRegistrationDetailTypeArguments() {
            return Stream.of(
                    Arguments.of(MarkType.MELTERS_MARK),
                    Arguments.of(LicenceType.ASSAYER_LICENCE),
                    Arguments.of(MarkType.ASSAYERS_MARK)
            );
        }

        @ParameterizedTest(name = "when {0} - then throw exception")
        @CsvSource(nullValues = "NULL", value = {
                "businessPartnerId missing, NULL, Juwelier, 11111111-1111-1111-1111-111111111111",
                "businessPartnerId empty, '', Juwelier, 11111111-1111-1111-1111-111111111111",
                "subjectRegistrationId missing, bpId, Juwelier, NULL"
        })
        void whenInvalidInput_thenThrowException(final String scenario, final String businessPartnerIdInput, final String businessActivityInput, final UUID subjectRegistrationIdInput) {
            assertThrows(ConstraintViolationException.class,
                    () -> handlerUnderTest.processRenewal(businessPartnerIdInput, businessActivityInput, null, subjectRegistrationIdInput));
        }

        @Test
        void whenSubjectRegistrationNotOwnedByBusinessPartner_thenThrowException() {
            final String requestingBusinessPartnerId = "2632563";
            final String ownerBusinessPartnerId = "9999999";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(requestingBusinessPartnerId)));
            final var ownerBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(ownerBusinessPartnerId)));
            final UUID subjectRegistrationId = UUID.randomUUID();
            storeActiveExternalRegistration(subjectRegistrationId, MarkType.RESPONSIBILITY_MARK, ownerBusinessPartner);

            assertThrows(SubjectRegistrationNotOwnedByBusinessPartnerException.class,
                    () -> handlerUnderTest.processRenewal(requestingBusinessPartnerId, "Juwelier", null, subjectRegistrationId));
        }

        @Test
        void whenSubjectRegistrationNotActive_thenThrowException() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeInactiveExternalRegistration(subjectRegistrationId, storedBusinessPartner);

            assertThrows(SubjectRegistrationNotActiveException.class, () -> handlerUnderTest.processRenewal(businessPartnerId, "Juwelier", null, subjectRegistrationId));
        }
    }

    @Nested
    class Deletion {

        @Test
        void whenValidDeletion_thenCreateApplicationWithNoDocumentTrackers() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, MarkType.RESPONSIBILITY_MARK, storedBusinessPartner);

            final var createdId = handlerUnderTest.processDeletion(businessPartnerId, subjectRegistrationId);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.DELETION);
            assertThat(foundApplication.getApplicationFlowType()).isEqualTo(ApplicationFlowType.DELETION);
            assertThat(foundApplication.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
            assertThat(foundApplication.getBusinessActivity()).isNull();
            assertThat(foundApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
            assertThat(foundApplication.getMarkImageSourceRegistration()).isNull();
            assertThat(foundApplication.getMarkImageSourceType()).isNull();
            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(any(Application.class));

            final var trackers = documentStatusTrackerJpaRepository.findAll();
            assertThat(trackers).isEmpty();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("documentFreeDeletionTypes")
        void givenActiveOwnedRegistration_whenDeletionCreatedAndSubmitted_thenNoDocumentsAndReadyForApproval(
                final RegistrationDetailType registrationDetailType) {
            final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
            final UUID subjectRegistrationId = UUID.randomUUID();
            storeActiveExternalRegistration(
                    subjectRegistrationId, registrationDetailType, businessPartner);

            final UUID applicationId = handlerUnderTest.processDeletion(
                    businessPartner.getId(), subjectRegistrationId);

            final var createdApplication = applicationRepository.findById(applicationId).orElseThrow();
            assertThat(createdApplication.getApplicationType()).isEqualTo(ApplicationType.DELETION);
            assertThat(createdApplication.getRegistrationDetailType()).isEqualTo(registrationDetailType);
            assertThat(createdApplication.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
            assertThat(createdApplication.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
            assertThat(documentStatusTrackerJpaRepository.findAll()).isEmpty();

            verify(publishTransactionalEventsPort).publishApplicationCreatedEvent(
                    argThat(application -> applicationId.equals(application.getId())));
        }

        private static Stream<RegistrationDetailType> documentFreeDeletionTypes() {
            return Stream.concat(
                    Stream.of(LicenceType.values()),
                    Stream.of(MarkType.values()));
        }

        @ParameterizedTest(name = "when deletion for {0} - then create application with not-needed audit status")
        @MethodSource("deletionRegistrationDetailTypeArguments")
        void whenValidDeletion_thenCreateApplicationWithNotNeededAuditStatus(final RegistrationDetailType registrationDetailType) {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final BusinessPartner storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeActiveExternalRegistration(subjectRegistrationId, registrationDetailType, storedBusinessPartner);

            final var createdId = handlerUnderTest.processDeletion(businessPartnerId, subjectRegistrationId);

            final var foundApplication = applicationRepository.findById(createdId).orElseThrow();
            assertThat(foundApplication.getRegistrationDetailType()).isEqualTo(registrationDetailType);
            assertThat(foundApplication.getApplicationType()).isEqualTo(ApplicationType.DELETION);
            assertThat(foundApplication.getAuditStatus()).isEqualTo(AuditStatus.NOT_NEEDED);
        }

        private static Stream<Arguments> deletionRegistrationDetailTypeArguments() {
            return Stream.of(
                    Arguments.of(LicenceType.MELTERS_LICENCE),
                    Arguments.of(MarkType.MELTERS_MARK),
                    Arguments.of(LicenceType.ASSAYER_LICENCE),
                    Arguments.of(MarkType.ASSAYERS_MARK)
            );
        }

        @ParameterizedTest(name = "when {0} - then throw exception")
        @CsvSource(nullValues = "NULL", value = {
                "businessPartnerId null, NULL, 22222222-2222-2222-2222-222222222222",
                "businessPartnerId empty, '', 22222222-2222-2222-2222-222222222222",
                "subjectRegistrationId missing, bpId, NULL"
        })
        void whenInvalidInput_thenThrowException(final String scenario, final String businessPartnerIdInput, final UUID subjectRegistrationIdInput) {
            assertThrows(ConstraintViolationException.class,
                         () -> handlerUnderTest.processDeletion(businessPartnerIdInput, subjectRegistrationIdInput));
        }

        @Test
        void whenSubjectRegistrationNotOwnedByBusinessPartner_thenThrowException() {
            final String requestingBusinessPartnerId = "2632563";
            final String ownerBusinessPartnerId = "9999999";
            storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(requestingBusinessPartnerId)));
            final var ownerBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(ownerBusinessPartnerId)));
            final UUID subjectRegistrationId = UUID.randomUUID();
            storeActiveExternalRegistration(subjectRegistrationId, MarkType.RESPONSIBILITY_MARK, ownerBusinessPartner);

            assertThrows(SubjectRegistrationNotOwnedByBusinessPartnerException.class,
                    () -> handlerUnderTest.processDeletion(requestingBusinessPartnerId, subjectRegistrationId));
        }

        @Test
        void whenSubjectRegistrationNotActive_thenThrowException() {
            final String businessPartnerId = "2632563";
            final UUID subjectRegistrationId = UUID.randomUUID();
            final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));
            storeInactiveExternalRegistration(subjectRegistrationId, storedBusinessPartner);

            assertThrows(SubjectRegistrationNotActiveException.class,
                    () -> handlerUnderTest.processDeletion(businessPartnerId, subjectRegistrationId));
        }
    }

    private void storeActiveExternalRegistration(final UUID registrationId, final RegistrationDetailType registrationDetailType, final BusinessPartner businessPartner) {
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.registrationId(registrationId).registrationDetailType(registrationDetailType).businessPartner(businessPartner).active(true)));
    }

    private void storeInactiveExternalRegistration(final UUID registrationId, final BusinessPartner businessPartner) {
        final RegistrationDetailType registrationDetailType = MarkType.RESPONSIBILITY_MARK;
        storageHelper.store(RegistrationReferenceGenerator.generate(r -> r.registrationId(registrationId).registrationDetailType(registrationDetailType).businessPartner(businessPartner).active(false)));
    }
}