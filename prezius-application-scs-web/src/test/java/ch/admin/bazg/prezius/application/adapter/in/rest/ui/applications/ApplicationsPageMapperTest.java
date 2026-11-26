package ch.admin.bazg.prezius.application.adapter.in.rest.ui.applications;

import ch.admin.bazg.prezius.application.api.ui.model.ApplicationListItemDto;
import ch.admin.bazg.prezius.application.api.ui.model.GetApplicationsPageResponseDto;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles(TEST)
@SpringBootTest(classes = {ApplicationsPageMapperImpl.class})
class ApplicationsPageMapperTest {
    @Autowired
    private ApplicationsPageMapper mapperUnderTest;

    @Test
    void mapsPageToDtoCorrectly() {
        // Arrange
        final BusinessPartner bp = BusinessPartner.builder()
                                                  .id("bp-1")
                                                  .name("Chimpanzini Bananini")
                                                  .build();
        final Application application = Application.builder()
                                                   .createdAt(Instant.parse("2023-10-31T10:00:00Z"))
                                                   .status(ApplicationStatus.SUBMITTED)
                                                   .businessPartner(bp)
                                                   .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                   .businessId("231031-PMAP-00-123456")
                                                   .build();
        final Page<Application> page = new PageImpl<>(List.of(application), PageRequest.of(2, 10), 21);

        // Act
        final GetApplicationsPageResponseDto mappedDto = mapperUnderTest.toDto(page);

        final var expectedItemDto = ApplicationListItemDto.builder()
                                                          .id(application.getId())
                                                          .registrationDetailType(ch.admin.bazg.prezius.application.api.ui.model.RegistrationDetailType.RESPONSIBILITY_MARK)
                                                          .submittedAt(LocalDate.parse("2023-10-31"))
                                                          .status(ch.admin.bazg.prezius.application.api.ui.model.ApplicationStatus.SUBMITTED)
                                                          .businessPartnerId(bp.getId())
                                                          .businessPartnerName(bp.getName())
                                                          .businessId("231031-PMAP-00-123456")
                                                          .build();
        final var expectedPageDto = GetApplicationsPageResponseDto.builder()
                                                                  .content(List.of(expectedItemDto))
                                                                  .pageNumber(2)
                                                                  .pageSize(10)
                                                                  .totalElements(21)
                                                                  .totalPages(3)
                                                                  .build();

        // Assert
        assertThat(mappedDto).isEqualTo(expectedPageDto);
    }

    @ParameterizedTest
    @EnumSource(LicenceType.class)
    @EnumSource(MarkType.class)
    @EnumSource(AgreementType.class)
    void toUiApiRegistrationDetailType_mapsLicenceType(final RegistrationDetailType domainType) {
        final var apiType = mapperUnderTest.toUiApiRegistrationDetailType(domainType);
        assertThat(apiType.name()).isEqualTo(domainType.getName());
    }

    @Test
    void toLocalDate_returnsNull_whenInstantIsNull() {
        final LocalDate result = mapperUnderTest.toLocalDate(null);
        assertThat(result).isNull();
    }
}
