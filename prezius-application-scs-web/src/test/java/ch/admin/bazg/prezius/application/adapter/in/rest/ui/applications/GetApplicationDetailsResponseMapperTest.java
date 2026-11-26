package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.adapter.in.rest.ui.BusinessPartnerMapperImpl;
import ch.admin.bazg.prezius.application.api.ui.model.ApplicationDetailsDto;
import ch.admin.bazg.prezius.application.api.ui.model.BusinessActivityType;
import ch.admin.bazg.prezius.application.api.ui.model.MarkImageSource;
import ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType;
import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForUserQuery;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistoryGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        GetApplicationDetailsResponseMapperImpl.class,
        RequiredDocumentMapperImpl.class,
        BusinessPartnerMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetApplicationDetailsResponseMapperTest {

    @Autowired
    private GetApplicationDetailsResponseMapper mapper;

    @Test
    void mapsAllFieldsCorrectly() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate(b -> b.id("bp-1").name("Test BP"));
        final var businessId = "231031-PMAP-00-123456";
        final var submittedAt = LocalDateTime.of(2026, Month.AUGUST, 12, 0, 0, 0);
        final var submittedTransitionHistory = ApplicationStatusHistoryGenerator.generate(
                a -> a.changedAt(submittedAt.atZone(ZoneId.of("Europe/Zurich")).toInstant()), ApplicationStatus.SUBMITTED);
        final var approvedTransitionHistory = ApplicationStatusHistoryGenerator.generate(
                a -> a.changedAt(Instant.now()), ApplicationStatus.APPROVED);
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.SUBMITTED)
                                                                      .createdAt(Instant.parse("2023-10-31T10:00:00Z"))
                                                                      .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                                      .businessId(businessId)
                                                                      .businessPartner(bp)
                                                                      .invoiceDocumentLink("my-link")
                                                                      .applicationStatusHistory(List.of(submittedTransitionHistory, approvedTransitionHistory))
                                                             );
        final var documentStatusTracker1 = DocumentStatusTracker.createNew(application, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        final var documentStatusTracker2 = DocumentStatusTracker.createNew(application, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.SUBMISSION)
                                                                .toBuilder()
                                                                .requiredVersion(2)
                                                                .uploadedVersion(2)
                                                                .lastUploadedFileId(UUID.randomUUID())
                                                                .build();

        final var output = new GetApplicationForUserQuery.Output(application, List.of(documentStatusTracker1, documentStatusTracker2));

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getStatus()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.SUBMITTED);
        assertThat(dto.getAuditStatus()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.AuditStatus.NOT_NEEDED);
        assertThat(dto.getSubmittedAt()).isEqualTo(submittedAt.toLocalDate());
        assertThat(dto.getRegistrationDetailType()).isEqualTo(RegistrationDetailType.ASSAYER_LICENCE);
        assertThat(dto.getBusinessId()).isEqualTo(businessId);
        assertThat(dto.getInvoiceDocumentLink()).isEqualTo(URI.create("my-link"));
        assertThat(dto.getBusinessPartner()).satisfies(businessPartnerDto -> {
            assertThat(businessPartnerDto.getId()).isEqualTo(bp.getId());
            assertThat(businessPartnerDto.getName()).isEqualTo(bp.getName());
            assertThat(businessPartnerDto.getAddressStreet()).isEqualTo(bp.getAddressStreet());
            assertThat(businessPartnerDto.getZipCode()).isEqualTo(bp.getAddressZipCode());
            assertThat(businessPartnerDto.getCity()).isEqualTo(bp.getAddressCity());
            assertThat(businessPartnerDto.getPhoneNumber()).isEqualTo(bp.getPhoneNumber());
            assertThat(businessPartnerDto.getEmail()).isEqualTo(bp.getEmail());
        });
        assertThat(dto.getRequiredDocuments()).satisfiesExactly(requiredDocumentDto -> {
            assertThat(requiredDocumentDto.getDocumentType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER);
            assertThat(requiredDocumentDto.getId()).isEqualTo(documentStatusTracker1.getId());
            assertThat(requiredDocumentDto.getFulfilled()).isFalse();
        }, requiredDocumentDto -> {
            assertThat(requiredDocumentDto.getDocumentType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.DocumentType.PHYSICAL_MARK_IMAGE);
            assertThat(requiredDocumentDto.getId()).isEqualTo(documentStatusTracker2.getId());
            assertThat(requiredDocumentDto.getFulfilled()).isTrue();
        });
        assertThat(dto.getApplicationType()).isEqualTo(ch.admin.bazg.prezius.application.api.ui.model.ApplicationType.NEW_REGISTRATION);
        assertThat(dto.getBusinessActivity()).isEqualTo("Juwelier");
        assertThat(dto.getMarkImageSource()).isEqualTo(MarkImageSource.FROM_EXISTING_REGISTRATION);
        assertThat(dto.getMarkImageSourceRegistrationId()).isNull();
        assertThat(dto.getSubjectRegistrationId()).isNull();
    }

    @Test
    void toLocalDateReturnsNullWhenInputIsNull() {
        assertThat(GetApplicationDetailsResponseMapper.toLocalDate(null)).isNull();
    }

    @Test
    void toRegistrationDetailTypeDtoReturnsNullWhenInputIsNull() {
        assertThat(GetApplicationDetailsResponseMapper.toRegistrationDetailTypeDto(null)).isNull();
    }

    @Test
    void mapsInvoiceDocumentLinkCorrectly() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate(b -> b.id("bp-1").name("Test BP"));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.SUBMITTED)
                                                                      .businessPartner(bp)
                                                                      .invoiceDocumentLink("https://example.com/invoice/12345")
                                                             );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getInvoiceDocumentLink()).isEqualTo(URI.create("https://example.com/invoice/12345"));
    }

    @Test
    void mapsInvoiceDocumentLinkToNullWhenSourceIsNull() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate(b -> b.id("bp-1").name("Test BP"));
        final var application = ApplicationGenerator.generate(a -> a
                                                                      .status(ApplicationStatus.SUBMITTED)
                                                                      .businessPartner(bp)
                                                                      .invoiceDocumentLink(null)
                                                             );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getInvoiceDocumentLink()).isNull();
    }

    @Test
    void mapMethodConvertsStringToUri() {
        // Arrange
        final var urlString = "https://example.com/document";

        // Act
        final URI result = mapper.map(urlString);

        // Assert
        assertThat(result).isEqualTo(URI.create(urlString));
    }

    @Test
    void mapMethodReturnsNullWhenInputIsNull() {
        // Act
        final URI result = mapper.map((String) null);

        // Assert
        assertThat(result).isNull();
    }

    @Test
    void mapsBusinessActivityCorrectly() {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .businessActivity("test")
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getBusinessActivity()).isEqualTo("test");
        assertThat(dto.getBusinessActivityTypes()).isEmpty();
    }

    @Test
    void mapsBusinessActivityToNullWhenSourceIsNull() {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .businessActivity(null)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getBusinessActivity()).isNull();
        assertThat(dto.getBusinessActivityTypes()).isEmpty();
    }

    @Test
    void mapsBusinessActivityTypesCorrectly() {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .businessActivityTypes(List.of(
                        ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType.FACTORY,
                        ch.admin.bazg.prezius.application.domain.valueobject.BusinessActivityType.WHOLESALE
                ))
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getBusinessActivityTypes()).containsExactly(BusinessActivityType.FACTORY, BusinessActivityType.WHOLESALE);
    }

    @ParameterizedTest
    @EnumSource(MarkImageSourceType.class)
    void mapsMarkImageSourceCorrectly(final MarkImageSourceType markImageSourceType) {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .markImageSourceType(markImageSourceType)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getMarkImageSource()).isEqualTo(MarkImageSource.fromValue(markImageSourceType.name()));
    }

    @Test
    void mapsMarkImageSourceToNullWhenSourceIsNull() {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .markImageSourceType(null)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getMarkImageSource()).isNull();
    }

    @Test
    void mapsMarkImageSourceRegistrationIdCorrectly() {
        final var bp = BusinessPartnerGenerator.generate();
        final var registrationReference = RegistrationReferenceGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .markImageSourceRegistration(registrationReference)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getMarkImageSourceRegistrationId()).isEqualTo(registrationReference.getRegistrationId());
    }

    @Test
    void mapsMarkImageSourceRegistrationIdToNullWhenSourceIsNull() {
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .markImageSourceRegistration(null)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());
        final ApplicationDetailsDto dto = mapper.toDto(output);
        assertThat(dto.getMarkImageSourceRegistrationId()).isNull();
    }

    @ParameterizedTest
    @EnumSource(ApplicationType.class)
    void mapsApplicationTypeCorrectly(final ApplicationType applicationType) {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .applicationType(applicationType)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getApplicationType()).isEqualTo(
                ch.admin.bazg.prezius.application.api.ui.model.ApplicationType.fromValue(applicationType.name()));
    }

    @Test
    void mapsSubjectRegistrationIdCorrectly() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate();
        final var subjectRegistrationId = UUID.randomUUID();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .subjectRegistrationId(subjectRegistrationId)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getSubjectRegistrationId()).isEqualTo(subjectRegistrationId);
    }

    @Test
    void mapsSubjectRegistrationIdToNullWhenSourceIsNull() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .subjectRegistrationId(null)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getSubjectRegistrationId()).isNull();
    }

    @Test
    void whenApplicationStatusHistoryListIsNull_thenSubmittedAtIsNull() {
        // Arrange
        final var bp = BusinessPartnerGenerator.generate();
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .businessPartner(bp)
                .applicationStatusHistory(null)
        );
        final var output = new GetApplicationForUserQuery.Output(application, List.of());

        // Act
        final ApplicationDetailsDto dto = mapper.toDto(output);

        // Assert
        assertThat(dto.getSubmittedAt()).isNull();
    }
}
