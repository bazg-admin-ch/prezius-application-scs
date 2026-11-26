package ch.admin.bazg.prezius.application.adapter.out.kafka;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.event.application.PreziusApplicationCreatedEvent;
import ch.admin.bazg.prezius.event.application.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(AvroWhitelistExtension.class)
class PreziusApplicationCreatedEventBuilderTest {

    @Test
    void build_whenValidApplication_thenSetParameters() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a.businessPartner(businessPartner));
        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationId()).isEqualTo(application.getId().toString());
        assertThat(event.getReferences().getApplicationReference().getApplicationBusinessId()).isEqualTo(application.getBusinessId());
        assertThat(event.getReferences().getApplicationReference().getRegistrationDetailType()).isEqualTo(RegistrationDetailType.valueOf(application.getRegistrationDetailType().getName()));
        assertThat(event.getReferences().getApplicationReference().getApplicationType()).isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationType.valueOf(application.getApplicationType().name()));
        assertThat(event.getReferences().getApplicationReference().getApplicationFlowType()).isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationFlowType.FULL);
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo(businessPartner.getId());
        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(application.getId().toString());
    }

    @Test
    void build_whenDeletionApplication_thenSetApplicationTypeDeletion() {
        final var application = ApplicationGenerator.generateWithApplicationType(ApplicationType.DELETION);
        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationType.DELETION);
        assertThat(event.getReferences().getApplicationReference().getApplicationFlowType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationFlowType.DELETION);
    }

    @Test
    void build_whenShortFlowApplication_thenSetApplicationFlowTypeShort() {
        final var application = ApplicationGenerator.generate(builder -> builder.registrationDetailType(LicenceType.PURCHASE_REGISTRATION));
        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getReferences().getApplicationReference().getApplicationFlowType())
                .isEqualTo(ch.admin.bazg.prezius.event.application.ApplicationFlowType.SHORT);
    }

    @Test
    void givenBuilderWithApplicationHavingSubmissionDocuments_whenBuild_thenPayloadContainsSubmissionDocumentTypes() {
        final var businessPartner = BusinessPartnerGenerator.generate();
        final var application = Application.createNewRegistration(MarkType.RESPONSIBILITY_MARK, businessPartner, null, MarkImageSourceType.UPLOAD, "Juwelier", null, null);

        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getPayload().getRequiredDocumentTypes())
                .containsExactlyInAnyOrder("EXTRACT_OF_COMMERCIAL_REGISTER", "MARK_IMAGE");
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("applicationDocumentArguments")
    void givenRegistrationScenario_whenBuildingCreatedEvent_thenSubmissionDocumentsMatch(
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

        final var event = PreziusApplicationCreatedEventBuilder.create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getPayload().getRequiredDocumentTypes()).containsExactlyInAnyOrderElementsOf(expectedDocumentTypes);
    }

    private static Stream<Arguments> applicationDocumentArguments() {
        final List<String> newRegistrationDocuments = List.of("EXTRACT_OF_COMMERCIAL_REGISTER", "MARK_IMAGE");
        final List<String> renewalDocuments = List.of("EXTRACT_OF_COMMERCIAL_REGISTER");
        return Stream.of(
                Arguments.of(ApplicationType.NEW_REGISTRATION, MarkType.COLLECTIVE_RESPONSIBILITY_MARK, newRegistrationDocuments),
                Arguments.of(ApplicationType.RENEWAL, MarkType.COLLECTIVE_RESPONSIBILITY_MARK, renewalDocuments),
                Arguments.of(ApplicationType.RENEWAL, LicenceType.INDIVIDUAL_MELTERS_LICENCE, renewalDocuments),
                Arguments.of(ApplicationType.NEW_REGISTRATION, LicenceType.INDIVIDUAL_MELTERS_LICENCE, newRegistrationDocuments)
        );
    }

    @Test
    void givenMarkImageFromExistingRegistration_whenBuild_thenPayloadContainsOnlySubmissionDocumentWithoutMarkImage() {
        final var application = Application.createNewRegistration(LicenceType.INDIVIDUAL_MELTERS_LICENCE, BusinessPartnerGenerator.generate(),
                RegistrationReferenceGenerator.generate(), MarkImageSourceType.FROM_EXISTING_REGISTRATION, "Juwelier", null, null);

        final PreziusApplicationCreatedEvent event = PreziusApplicationCreatedEventBuilder
                .create()
                .application(application)
                .idempotenceId(application.getId().toString())
                .build();

        assertThat(event.getPayload().getRequiredDocumentTypes()).containsExactly("EXTRACT_OF_COMMERCIAL_REGISTER");
    }

    @Test
    void build_whenApplicationIsNull_thenThrowException() {
        final var builder = PreziusApplicationCreatedEventBuilder
                .create()
                .application(null)
                .idempotenceId("123");

        assertThrows(AvroMessageBuilderException.class, builder::build);
    }
}
