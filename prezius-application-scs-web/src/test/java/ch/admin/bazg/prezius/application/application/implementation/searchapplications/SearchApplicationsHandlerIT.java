package ch.admin.bazg.prezius.application.application.implementation.searchapplications;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SearchApplicationsUseCase;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.RegistrationType;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchApplicationsHandlerIT extends ITBase {

    @Autowired
    private SearchApplicationsHandler handler;

    @Test
    void search_whenAllFiltersSet_thenOnlyMatchingApplicationReturned() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var now = Instant.now();
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                .businessPartner(bp1)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .createdAt(now.minusSeconds(1000))));
        // Non-matching
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.MELTERS_MARK)
                      .businessPartner(bp1)
                      .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                      .createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                      .businessPartner(bp1)
                      .status(ApplicationStatus.SUBMITTED)
                      .createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                      .businessPartner(bp1)
                      .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                      .createdAt(now.minusSeconds(2000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                      .businessPartner(bp2)
                      .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                      .createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                      .businessPartner(bp1)
                      .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                      .createdAt(now.minusSeconds(100))));
        storageHelper.store(ApplicationGenerator.generate(a -> a
                .registrationDetailType(LicenceType.ASSAYER_LICENCE)
                .businessPartner(bp1)
                .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                .createdAt(now.minusSeconds(1000))));

        final var filter = new SearchApplicationsUseCase.Filter(
                MarkType.RESPONSIBILITY_MARK,
                bp1.getId(),
                now.minusSeconds(500),
                now.minusSeconds(1500),
                app1.getBusinessId(),
                List.of(ApplicationStatus.AWAITING_CUSTOMER_ACTION),
                null,
                "createdAt",
                true
        );
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.EMPLOYEE_EMK,
                null,
                List.of(RegistrationType.MARK)
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
            assertThat(application.getBusinessPartner().getId()).isEqualTo(bp1.getId());
            assertThat(application.getBusinessPartner().getName()).isEqualTo(bp1.getName()); // verify BP details are loaded
        });
    }

    @Test
    void search_asBusinessPartner_onlyOwnApplicationsReturned() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp1)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp2)));

        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp1.getId(),
                null
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });
    }


    @Test
    void search_asEmployee_withAllowedTypes_onlyAllowedTypesReturned() {
        final var now = Instant.now();
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(
                ApplicationGenerator.generate(a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                    .businessPartner(bp)
                                                    .status(ApplicationStatus.SUBMITTED)
                                                    .createdAt(now.minusSeconds(200))));
        final var app2 = storageHelper.store(
                ApplicationGenerator.generate(a -> a.registrationDetailType(LicenceType.ASSAYER_LICENCE)
                                                    .businessPartner(bp)
                                                    .status(ApplicationStatus.SUBMITTED)
                                                    .createdAt(now.minusSeconds(100))));
        storageHelper.store(ApplicationGenerator.generate(a -> a.registrationDetailType(AgreementType.AGREEMENT_TYPE_ONE).businessPartner(bp)));

        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.EMPLOYEE_EMK,
                null,
                List.of(RegistrationType.MARK, RegistrationType.LICENCE)
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        }, application -> {
            assertThat(application.getId()).isEqualTo(app2.getId());
        });
    }

    @Test
    void search_asEmployee_doesNotSeeDraftApplications() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.DRAFT)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));

        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.EMPLOYEE_EMK,
                null,
                Arrays.asList(RegistrationType.values())
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app2.getId());
        });
    }

    @Test
    void search_whenActorTypeSystem_thenNothingReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.DRAFT)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.SYSTEM,
                null,
                null
        );
        final Page<Application> result = handler.search(input);
        assertThat(result.getContent()).isEmpty();
    }

    @Test
    void search_whenInputIsNull_thenConstraintViolationException() {
        assertThatThrownBy(() -> handler.search(null))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void search_whenFilterIsNull_thenConstraintViolationException() {
        final var input = new SearchApplicationsUseCase.Input(
                null,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                "someId",
                null
        );
        assertThatThrownBy(() -> handler.search(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void search_whenAuthenticatedActorTypeIsNull_thenConstraintViolationException() {
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                null,
                "someId",
                null
        );
        assertThatThrownBy(() -> handler.search(input))
                .isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void search_asBusinessPartner_withBusinessPartnerIdFilter_thenFilterIsIgnored() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp1)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp2)));
        final var filter = new SearchApplicationsUseCase.Filter(null, bp2.getId(), null, null, null, null, null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp1.getId(),
                null
        );
        final Page<Application> result = handler.search(input);
        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });
    }

    @Test
    void search_asBusinessPartner_filterByApplicationStatus_thenOnlyMatchingReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.DRAFT)));
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, List.of(ApplicationStatus.SUBMITTED), null, "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        final Page<Application> result = handler.search(input);
        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });
    }

    @Test
    void search_asBusinessPartner_filterByApplicationType_thenOnlyMatchingReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var renewalApp = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).applicationType(ApplicationType.RENEWAL)));
        final var deletionApp = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).applicationType(ApplicationType.DELETION)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).applicationType(ApplicationType.NEW_REGISTRATION)));

        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, List.of(ApplicationType.RENEWAL, ApplicationType.DELETION), "createdAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(Application::getId)
                .containsExactlyInAnyOrder(renewalApp.getId(), deletionApp.getId());
    }

    @Test
    void search_sortByBusinessPartnerName_ascending() {
        final var bpA = storageHelper.store(BusinessPartnerGenerator.generate(b -> b.name("A-partner")));
        final var bpB = storageHelper.store(BusinessPartnerGenerator.generate(b -> b.name("B-partner")));
        storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).businessPartner(bpA)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.status(ApplicationStatus.SUBMITTED).businessPartner(bpB)));
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "businessPartner.name", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.EMPLOYEE_EMK,
                null,
                Arrays.asList(RegistrationType.values())
        );
        // Add both applications to the same business partner for a fair test
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bpA)));
        final Page<Application> result = handler.search(input);
        assertThat(result.getContent()).extracting(a -> a.getBusinessPartner().getName()).isSorted();
    }

    @Test
    void search_sortByStatus_descending() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "status", false);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        final Page<Application> result = handler.search(input);
        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        }, application -> {
            assertThat(application.getId()).isEqualTo(app2.getId());
        });
    }

    @Test
    void search_whenSortColumnIsInvalid_thenConstraintViolationException() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp)));
        final var filter = new SearchApplicationsUseCase.Filter(null, null, null, null, null, null, null, "paidAt", true);
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        assertThatThrownBy(() -> handler.search(input))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("sortColumn must be one of");
    }

    @Test
    void search_asBusinessPartner_withRegistrationDetailTypeFilter_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a
                .businessPartner(bp)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)));
        // Non-matching registrationDetailType
        storageHelper.store(ApplicationGenerator.generate(a -> a
                .businessPartner(bp)
                .registrationDetailType(MarkType.MELTERS_MARK)));
        storageHelper.store(ApplicationGenerator.generate(a -> a
                .businessPartner(bp)
                .registrationDetailType(LicenceType.ASSAYER_LICENCE)));

        final var filter = new SearchApplicationsUseCase.Filter(
                MarkType.RESPONSIBILITY_MARK, // registrationDetailType filter
                null,
                null,
                null,
                null,
                null,
                null,
                "createdAt",
                true
        );
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent())
                .satisfiesExactly(application -> {
                    assertThat(application.getId()).isEqualTo(app1.getId());
                });
    }

    @Test
    void search_withMultipleApplicationStatuses_thenAllMatchingStatusesReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final var app3 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.FINAL_REWORK_REQUESTED)));
        final var app4 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.AWAITING_PAYMENT)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.APPROVED)));

        final var filter = new SearchApplicationsUseCase.Filter(
                null,
                null,
                null,
                null,
                null,
                List.of(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, ApplicationStatus.AWAITING_CUSTOMER_ACTION, 
                        ApplicationStatus.FINAL_REWORK_REQUESTED, ApplicationStatus.AWAITING_PAYMENT),
                null,
                "createdAt",
                true
        );
        final var input = new SearchApplicationsUseCase.Input(
                filter,
                0,
                10,
                ActorType.BUSINESS_PARTNER,
                bp.getId(),
                null
        );
        final Page<Application> result = handler.search(input);

        assertThat(result.getContent()).hasSize(4);
        assertThat(result.getContent()).extracting(Application::getId)
                .containsExactlyInAnyOrder(app1.getId(), app2.getId(), app3.getId(), app4.getId());
    }
}
