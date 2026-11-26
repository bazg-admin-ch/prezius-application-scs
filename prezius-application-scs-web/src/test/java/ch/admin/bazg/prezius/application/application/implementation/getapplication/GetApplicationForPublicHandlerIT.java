package ch.admin.bazg.prezius.application.application.implementation.getapplication;

import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.RegistrationReferenceJpaRepository;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetApplicationForPublicHandlerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "test-bp-id";
    private BusinessPartner businessPartner;

    private final GetApplicationForPublicHandler handlerUnderTest;
    private final ApplicationJpaRepository applicationRepository;
    private final BusinessPartnerRepository businessPartnerRepository;
    private final RegistrationReferenceJpaRepository registrationReferenceRepository;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID)));
    }

    @Test
    void getApplication_whenApplicationExists_thenReturnApplication() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);

        final var result = handlerUnderTest.getApplication(app.getId());

        assertThat(result).isNotNull();
        assertThat(result.application().getId()).isEqualTo(app.getId());
        assertThat(result.application().getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void getApplication_whenApplicationDoesNotExist_thenThrowException() {
        final var nonExistentId = UUID.randomUUID();

        assertThatThrownBy(() -> handlerUnderTest.getApplication(nonExistentId))
                .isInstanceOf(ApplicationNotFoundException.class)
                .hasMessageContaining(nonExistentId.toString());
    }

    @Test
    void getApplication_whenApplicationIdIsNull_thenThrowException() {
        assertThatThrownBy(() -> handlerUnderTest.getApplication(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void getApplication_whenBusinessPartnerDetailsAreLoaded_thenVerifyEagerLoading() {
        final var app = persistApplication(ApplicationStatus.SUBMITTED, LicenceType.ASSAYER_LICENCE);

        final var result = handlerUnderTest.getApplication(app.getId());

        // Verify business partner is eagerly loaded via @EntityGraph
        assertThat(result.application().getBusinessPartner()).isNotNull();
        assertThat(result.application().getBusinessPartner().getId()).isEqualTo(BUSINESS_PARTNER_ID);
        assertThat(result.application().getBusinessPartner().getEmail()).isEqualTo(businessPartner.getEmail());
    }

    @Test
    void getApplication_withDifferentStatuses_thenAllAreAccessible() {
        final var draftApp = persistApplication(ApplicationStatus.DRAFT, LicenceType.ASSAYER_LICENCE);
        final var submittedApp = persistApplication(ApplicationStatus.SUBMITTED, AgreementType.AGREEMENT_TYPE_ONE);
        final var approvedApp = persistApplication(ApplicationStatus.APPROVED, MarkType.RESPONSIBILITY_MARK);

        assertThat(handlerUnderTest.getApplication(draftApp.getId()).application().getStatus()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(handlerUnderTest.getApplication(submittedApp.getId()).application().getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(handlerUnderTest.getApplication(approvedApp.getId()).application().getStatus()).isEqualTo(ApplicationStatus.APPROVED);
    }

    @Test
    void getApplication_whenSubjectRegistrationExists_thenReturnSubjectRegistrationExpiry() {
        final RegistrationReference subjectRegistration = registrationReferenceRepository.save(RegistrationReferenceGenerator.generate(r ->
                r.businessPartner(businessPartner)
                 .expiresOn(LocalDate.of(2030, 9, 2))));
        final Application application = applicationRepository.save(ApplicationGenerator.generate(a -> a
                .status(ApplicationStatus.SUBMITTED)
                .subjectRegistrationId(subjectRegistration.getRegistrationId())
                .businessPartner(businessPartner)));

        final var result = handlerUnderTest.getApplication(application.getId());

        assertThat(result.subjectRegistrationExpiresOn()).isEqualTo(LocalDate.of(2030, 9, 2));
    }

    // --- Helper methods ---
    private Application persistApplication(final ApplicationStatus status, final RegistrationDetailType type) {
        final Application app = ApplicationGenerator.generate(a ->
                                                                      a.status(status)
                                                                       .registrationDetailType(type)
                                                                       .businessPartner(businessPartner)
                                                             );
        return applicationRepository.save(app);
    }
}
