package ch.admin.bazg.prezius.application.adapter.in.rest.publicapi;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetApplicationForPublicQuery;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.MarkAttributes;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.application.publicapi.model.RegistrationApplicationDto;
import ch.admin.bazg.prezius.application.publicapi.model.RegistrationDetailType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {
        GetApplicationPublicResponseMapperImpl.class
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetApplicationPublicResponseMapperTest {

    @Autowired
    private GetApplicationPublicResponseMapper mapper;

    public static final UUID MARK_IMAGE_SOURCE_REGISTRATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final UUID SUBJECT_REGISTRATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    public static final UUID REQUIRED_REGISTRATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Test
    void toDto_mapsAllFieldsCorrectly() {
        // Arrange
        final var businessPartner = BusinessPartner.builder()
                                                   .id("BP-123456")
                                                   .name("Test Business Partner")
                                                   .build();
        final var createdAt = Instant.parse("2025-11-15T10:30:00Z");
        final var businessId ="BID-355";
        final var frameIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        final var descriptorIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        final RegistrationReference registrationReference = RegistrationReferenceGenerator.generate(r -> r.registrationId(MARK_IMAGE_SOURCE_REGISTRATION_ID));
        final var application = ApplicationGenerator.generate(a -> a
                .businessId(businessId)
                .status(ApplicationStatus.SUBMITTED)
                .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                .createdAt(createdAt)
                .markImageSourceRegistration(registrationReference)
                .subjectRegistrationId(SUBJECT_REGISTRATION_ID)
                .requiredRegistrationId(REQUIRED_REGISTRATION_ID)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .markAttributes(MarkAttributes.of("AB CD", "0012 34", frameIds, descriptorIds))
                .businessPartner(businessPartner));
        final var subjectRegistrationExpiresOn = LocalDate.of(2030, 9, 2);

        // Act
        final RegistrationApplicationDto mappedDto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, subjectRegistrationExpiresOn));

        // Assert
        assertThat(mappedDto).isNotNull();
        assertThat(mappedDto.getBusinessPartnerId()).isEqualTo("BP-123456");
        assertThat(mappedDto.getRegistrationDetailType()).isEqualTo(RegistrationDetailType.ASSAYER_LICENCE);
        assertThat(mappedDto.getStatus()).isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.SUBMITTED);
        assertThat(mappedDto.getSubmittedAt()).isEqualTo(createdAt.atZone(ZoneId.systemDefault()).toLocalDate());
        assertThat(mappedDto.getMarkImageSourceRegistrationId()).isEqualTo(MARK_IMAGE_SOURCE_REGISTRATION_ID);
        assertThat(mappedDto.getSubjectRegistrationId()).isEqualTo(SUBJECT_REGISTRATION_ID);
        assertThat(mappedDto.getRequiredRegistrationId()).isEqualTo(REQUIRED_REGISTRATION_ID);
        assertThat(mappedDto.getApplicationType()).isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationType.NEW_REGISTRATION);
        assertThat(mappedDto.getBusinessId()).isEqualTo(businessId);
        assertThat(mappedDto.getAuditPending()).isFalse();
        assertThat(mappedDto.getSubjectRegistrationExpiresOn()).isEqualTo(subjectRegistrationExpiresOn);
        assertThat(mappedDto.getCharactersCombination()).isEqualTo("AB CD");
        assertThat(mappedDto.getNumbersCombination()).isEqualTo("0012 34");
        assertThat(mappedDto.getMarkFrameIds()).containsExactlyElementsOf(frameIds);
        assertThat(mappedDto.getMarkDescriptorIds()).containsExactlyElementsOf(descriptorIds);
    }

    @Test
    void givenPartialMarkAttributes_whenMapping_thenMapsOnlyProvidedValues() {
        final var application = ApplicationGenerator.generate(builder -> builder
                .markAttributes(MarkAttributes.of("AB", null, null, null)));

        final var dto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, null));

        assertThat(dto.getCharactersCombination()).isEqualTo("AB");
        assertThat(dto.getNumbersCombination()).isNull();
        assertThat(dto.getMarkFrameIds()).isEmpty();
        assertThat(dto.getMarkDescriptorIds()).isEmpty();
    }

    @Test
    void givenNoMarkAttributes_whenMapping_thenLeavesAttributeValuesEmpty() {
        final var application = ApplicationGenerator.generate(builder -> builder.markAttributes(null));

        final var dto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, null));

        assertThat(dto.getCharactersCombination()).isNull();
        assertThat(dto.getNumbersCombination()).isNull();
        assertThat(dto.getMarkFrameIds()).isEmpty();
        assertThat(dto.getMarkDescriptorIds()).isEmpty();
    }

    @Test
    void toDto_whenAuditStatusIsPending_thenAuditPendingBooleanIsTrue() {
        // Arrange
        final var application = ApplicationGenerator.generate(a -> a
                .auditStatus(AuditStatus.PENDING));
        final var subjectRegistrationExpiresOn = LocalDate.of(2030, 9, 2);

        // Act
        final RegistrationApplicationDto mappedDto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, subjectRegistrationExpiresOn));

        // Assert
        assertThat(mappedDto.getAuditPending()).isTrue();
    }

    @Test
    void toDto_whenStatusIsCancelled_thenMapCorrectly() {
        // Arrange
        final var application = ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.CANCELLED)
                .auditStatus(AuditStatus.PENDING));

        // Act
        final RegistrationApplicationDto mappedDto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, null));

        // Assert
        assertThat(mappedDto.getStatus()).isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.CANCELED);
        assertThat(mappedDto.getAuditPending()).isFalse();
    }


    @Test
    void toDto_whenCreatedAtIsNull_thenSubmittedAtIsNull() {
        // Arrange
        final var application = ApplicationGenerator.generate(a -> a.createdAt(null));

        // Act
        final RegistrationApplicationDto mapperDto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, null));

        // Assert
        assertThat(mapperDto.getSubmittedAt()).isNull();
    }


    @Test
    void toApplicationStatusDto_convertsAllStatusesCorrectly() {
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.DRAFT))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.DRAFT);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.SUBMITTED))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.SUBMITTED);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.CUSTOMER_REVIEW_REQUESTED);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.AWAITING_CUSTOMER_ACTION))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.AWAITING_CUSTOMER_ACTION);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.AWAITING_PAYMENT))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.AWAITING_PAYMENT);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.READY_FOR_APPROVAL))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.READY_FOR_APPROVAL);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.FINAL_REWORK_REQUESTED))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.FINAL_REWORK_REQUESTED);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.APPROVED))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.APPROVED);
        assertThat(mapper.toApplicationStatusDto(ApplicationStatus.CANCELLED))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationStatus.CANCELED);
    }

    @Test
    void toRegistrationDetailTypeDto_convertsAllTypesCorrectly() {
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(null))
                .isNull();
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(MarkType.RESPONSIBILITY_MARK))
                .isEqualTo(RegistrationDetailType.RESPONSIBILITY_MARK);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(MarkType.MELTERS_MARK))
                .isEqualTo(RegistrationDetailType.MELTERS_MARK);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(MarkType.INDIVIDUAL_MELTERS_MARK))
                .isEqualTo(RegistrationDetailType.INDIVIDUAL_MELTERS_MARK);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(MarkType.ASSAYERS_MARK))
                .isEqualTo(RegistrationDetailType.ASSAYERS_MARK);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(MarkType.COLLECTIVE_RESPONSIBILITY_MARK))
                .isEqualTo(RegistrationDetailType.COLLECTIVE_RESPONSIBILITY_MARK);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.MELTERS_LICENCE))
                .isEqualTo(RegistrationDetailType.MELTERS_LICENCE);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.INDIVIDUAL_MELTERS_LICENCE))
                .isEqualTo(RegistrationDetailType.INDIVIDUAL_MELTERS_LICENCE);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.ASSAYER_LICENCE))
                .isEqualTo(RegistrationDetailType.ASSAYER_LICENCE);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.PURCHASE_LICENCE))
                .isEqualTo(RegistrationDetailType.PURCHASE_LICENCE);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.PURCHASE_REGISTRATION))
                .isEqualTo(RegistrationDetailType.PURCHASE_REGISTRATION);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING))
                .isEqualTo(RegistrationDetailType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(AgreementType.AGREEMENT_TYPE_ONE))
                .isEqualTo(RegistrationDetailType.AGREEMENT_TYPE_ONE);
        assertThat(GetApplicationPublicResponseMapper.toRegistrationDetailTypeDto(AgreementType.AGREEMENT_TYPE_TWO))
                .isEqualTo(RegistrationDetailType.AGREEMENT_TYPE_TWO);
    }

    @Test
    void toApplicationStatusDto_whenNull_thenReturnsNull() {
        assertThat(mapper.toApplicationStatusDto(null)).isNull();
    }

    @Test
    void toApplicationTypeDto_convertsAllTypesCorrectly() {
        assertThat(mapper.toApplicationTypeDto(ApplicationType.NEW_REGISTRATION))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationType.NEW_REGISTRATION);
        assertThat(mapper.toApplicationTypeDto(ApplicationType.RENEWAL))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationType.RENEWAL);
        assertThat(mapper.toApplicationTypeDto(ApplicationType.DELETION))
                .isEqualTo(ch.admin.bazg.prezius.application.publicapi.model.ApplicationType.DELETION);
    }

    @Test
    void toApplicationTypeDto_whenNull_thenReturnsNull() {
        assertThat(mapper.toApplicationTypeDto(null)).isNull();
    }

    @Test
    void toDto_whenApplicationTypeIsNull_thenApplicationTypeIsNull() {
        // Arrange
        final var application = ApplicationGenerator.generate(a -> a.applicationType(null));

        // Act
        final RegistrationApplicationDto mappedDto = mapper.toDto(new GetApplicationForPublicQuery.Output(application, null));

        // Assert
        assertThat(mappedDto.getApplicationType()).isNull();
    }
}
