package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationAcceptedEventBuilderTest {

    @Test
    void givenResponsibilityMark_whenBuild_thenPayloadContainsApprovalDocumentTypes() {
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, BusinessPartnerGenerator.generate(), null, MarkImageSourceType.UPLOAD, "Juwelier", null, null);

        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(application.getId().toString())
                .application(application)
                .build();

        assertThat(event.getPayload().getRequiredApprovalDocumentTypes()).containsExactly("PHYSICAL_MARK_IMAGE");
    }

    @Test
    void givenMarkImageFromExistingRegistration_whenBuild_thenPayloadContainsPhysicalMarkImageApprovalDocumentType() {
        final var application = Application.createNewRegistration(LicenceType.INDIVIDUAL_MELTERS_LICENCE, BusinessPartnerGenerator.generate(),
                RegistrationReferenceGenerator.generate(), MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);

        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(application.getId().toString())
                .application(application)
                .build();

        assertThat(event.getPayload().getRequiredApprovalDocumentTypes()).containsExactly("PHYSICAL_MARK_IMAGE");
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("approvalDocumentArguments")
    void givenRegistrationScenario_whenBuildingAcceptedEvent_thenApprovalDocumentsMatch(
            final ApplicationType applicationType,
            final ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType registrationDetailType,
            final List<String> expectedDocumentTypes) {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = switch (applicationType) {
            case NEW_REGISTRATION -> Application.createNewRegistration(
                    registrationDetailType, businessPartner, null, MarkImageSourceType.UPLOAD, "Juwelier", null, null);
            case RENEWAL -> Application.createRenewal(
                    registrationDetailType, businessPartner, "Juwelier", null, UUID.randomUUID());
            case DELETION -> Application.createDeletion(registrationDetailType, businessPartner, UUID.randomUUID());
        };

        final var event = PreziusApplicationAcceptedEventBuilder.create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getPayload().getRequiredApprovalDocumentTypes()).containsExactlyInAnyOrderElementsOf(expectedDocumentTypes);
    }

    private static Stream<Arguments> approvalDocumentArguments() {
        final List<String> newRegistrationDocuments = List.of("PHYSICAL_MARK_IMAGE");
        return Stream.of(
                Arguments.of(ApplicationType.NEW_REGISTRATION, MarkType.COLLECTIVE_RESPONSIBILITY_MARK, newRegistrationDocuments),
                Arguments.of(ApplicationType.RENEWAL, MarkType.COLLECTIVE_RESPONSIBILITY_MARK, List.of()),
                Arguments.of(ApplicationType.RENEWAL, LicenceType.INDIVIDUAL_MELTERS_LICENCE, List.of())
        );
    }

    @Test
    void whenApplicationIsNull_thenThrowException() {
        final var eventBuilder = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId("test-id");
        assertThatThrownBy(eventBuilder::build)
                .isInstanceOf(AvroMessageBuilderException.class)
                .hasMessageContaining("PreziusApplicationAcceptedEvent.application");
    }

    @Test
    void whenApplicationIsValid_thenBuildEvent() {
        final var application = ApplicationGenerator.generate();
        final String idempotenceId = application.getId().toString();

        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .build();

        assertThat(event).isNotNull();
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(idempotenceId);
        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(event.getReferences().getApplicationReference().getType()).isEqualTo("MARK");
        assertThat(event.getReferences().getApplicationReference().getRegistrationDetailType()).isEqualTo(RegistrationDetailType.RESPONSIBILITY_MARK);
        assertThat(event.getReferences().getApplicationReference().getApplicationType()).isEqualTo(ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationType.NEW_REGISTRATION);
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(application.getBusinessPartner().getId());
    }

    @ParameterizedTest
    @EnumSource(ApplicationType.class)
    void whenApplicationHasAnyApplicationType_thenApplicationTypeIsMappedCorrectly(final ApplicationType applicationType) {
        final var application = ApplicationGenerator.generate(a -> a.applicationType(applicationType));

        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(application.getId().toString())
                .application(application)
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationType().name()).isEqualTo(applicationType.name());
    }

    @ParameterizedTest
    @EnumSource(MarkType.class)
    @EnumSource(LicenceType.class)
    @EnumSource(AgreementType.class)
    void whenApplicationHasAnyRegistrationDetailType_thenRegistrationDetailTypeIsMappedCorrectly(
            final ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType registrationDetailType) {
        final var application = ApplicationGenerator.generate(a -> a.registrationDetailType(registrationDetailType));
        final String idempotenceId = application.getId().toString();

        final PreziusApplicationAcceptedEvent event = PreziusApplicationAcceptedEventBuilder
                .create()
                .idempotenceId(idempotenceId)
                .application(application)
                .build();

        assertThat(event.getReferences().getApplicationReference().getRegistrationDetailType().name()).isEqualTo(registrationDetailType.getName());
        assertThat(event.getReferences().getApplicationReference().getType()).isEqualTo(registrationDetailType.getType().name());
    }
}
