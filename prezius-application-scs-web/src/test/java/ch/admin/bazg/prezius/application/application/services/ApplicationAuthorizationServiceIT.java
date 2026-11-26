package ch.admin.bazg.prezius.application.application.services;

import ch.admin.bazg.prezius.application.application.ports.common.ApplicationAuthorizationServiceInput;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.DeleteApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.SearchApplicationsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.exception.EmployeeNotAuthorizedForApplicationCategoryException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

class ApplicationAuthorizationServiceIT extends ITBase {

    private static final UUID APPLICATION_ID = UUID.randomUUID();
    private static final LicenceType LICENCE_TYPE = LicenceType.ASSAYER_LICENCE;
    private static final String BUSINESS_PARTNER_ID = "10001234";

    @Autowired
    private ApplicationAuthorizationService serviceUnderTest;

    @MockitoBean
    private GetApplicationPort getApplicationPort;
    @MockitoBean
    private StoreApplicationPort storeApplicationPort;
    @MockitoBean
    private SearchApplicationsPort searchApplicationsPort;
    @MockitoBean
    private DeleteApplicationPort deleteApplicationPort;

    void mockGetApplicationPort(final ApplicationStatus applicationStatus) {
        final var businessPartner = BusinessPartnerGenerator.generate(bp -> bp.id(BUSINESS_PARTNER_ID));
        final var application = ApplicationGenerator.generate(builder -> builder
                .registrationDetailType(LICENCE_TYPE)
                .businessPartner(businessPartner)
                .status(applicationStatus));
        when(getApplicationPort.getById(APPLICATION_ID)).thenReturn(Optional.ofNullable(application));
    }

    @Test
    void getApplication_whenGoodInput_thenReturnApplication() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        final Application application = serviceUnderTest.getApplication(input);

        assertThat(application).isNotNull();
    }

    @Test
    void getApplication_whenActorTypeSystem_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.SYSTEM, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        assertThrows(ApplicationNotFoundException.class, () -> serviceUnderTest.getApplication(input));
    }

    @Test
    void getApplication_whenUuidNotFound_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(UUID.randomUUID(), ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.LICENCE));

        assertThrows(ApplicationNotFoundException.class, () -> serviceUnderTest.getApplication(input));
    }

    @Test
    void getApplication_whenActorBusinessPartnerAndAllowedBusinessPartnerIdIsNull_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.BUSINESS_PARTNER, null, List.of(RegistrationType.LICENCE));

        assertThrows(ApplicationNotOwnedByBusinessPartnerException.class, () -> serviceUnderTest.getApplication(input));
    }

    @Test
    void getApplication_whenActorBusinessPartnerAndAllowedBusinessPartnerIdIsDifferent_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.BUSINESS_PARTNER, "abcd", List.of(RegistrationType.LICENCE));

        assertThrows(ApplicationNotOwnedByBusinessPartnerException.class, () -> serviceUnderTest.getApplication(input));
    }

    @Test
    void getApplication_whenActorEmkEmployeeAndAllowedTypesIsNull_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, null);

        assertThrows(EmployeeNotAuthorizedForApplicationCategoryException.class, () -> serviceUnderTest.getApplication(input));
    }

    @Test
    void getApplication_whenActorEmkEmployeeAndTypeNotInAllowedList_thenThrowException() {
        mockGetApplicationPort(ApplicationStatus.SUBMITTED);
        final ApplicationAuthorizationServiceInput input = new ApplicationAuthorizationServiceInput(APPLICATION_ID, ActorType.EMPLOYEE_EMK, BUSINESS_PARTNER_ID, List.of(RegistrationType.MARK, RegistrationType.AGREEMENT));

        assertThrows(EmployeeNotAuthorizedForApplicationCategoryException.class, () -> serviceUnderTest.getApplication(input));
    }
}
