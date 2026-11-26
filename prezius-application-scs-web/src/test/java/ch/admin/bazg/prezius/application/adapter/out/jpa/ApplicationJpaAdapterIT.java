package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistoryGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ApplicationJpaAdapterIT extends ITBase {

    private final ApplicationJpaAdapter adapterUnderTest;

    @Test
    void getById_whenApplicationExists_thenReturnApplication() {
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(a -> a.applicationStatusHistory(List.of(ApplicationStatusHistoryGenerator.generate()))));
        final Optional<Application> result = adapterUnderTest.getById(existingApplication.getId());
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(existingApplication.getId());
        assertThat(result.get().getBusinessPartner().getId()).isEqualTo(existingApplication.getBusinessPartner().getId());
        assertThat(result.get().getApplicationStatusHistory()).isNotEmpty();
    }

    @Test
    void getById_whenApplicationNotExists_thenReturnEmpty() {
        assertThat(adapterUnderTest.getById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void store_whenCalledWithNewApplication_thenApplicationStored() {
        final var storedBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var newApplication = ApplicationGenerator.generate(a -> a.businessPartner(storedBusinessPartner));
        final var stored = adapterUnderTest.store(newApplication);
        final var foundApplication = applicationRepository.findById(stored.getId()).orElseThrow();
        assertThat(foundApplication.getId()).isEqualTo(stored.getId());
        assertThat(foundApplication.getBusinessPartner().getId()).isEqualTo(newApplication.getBusinessPartner().getId());
    }

    @Test
    void search_whenAllFiltersSet_thenOnlyMatchingApplicationReturned() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var now = Instant.now();
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                .businessPartner(bp1)
                .status(ApplicationStatus.DRAFT)
                .createdAt(now.minusSeconds(1000))));
        // Non-matching applications
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.MELTERS_MARK).businessPartner(bp1).status(ApplicationStatus.DRAFT).createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK).businessPartner(bp2).status(ApplicationStatus.DRAFT).createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK).businessPartner(bp1).status(ApplicationStatus.SUBMITTED).createdAt(now.minusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK).businessPartner(bp1).status(ApplicationStatus.DRAFT).createdAt(now.plusSeconds(1000))));
        storageHelper.store(ApplicationGenerator.generate(
                a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK).businessPartner(bp1).status(ApplicationStatus.DRAFT).createdAt(now.minusSeconds(2000))));

        final String businessId = app1.getBusinessId();
        final Page<Application> result = adapterUnderTest.search(b -> b
                                                                         .registrationDetailTypes(Set.of(MarkType.RESPONSIBILITY_MARK))
                                                                         .businessPartnerId(bp1.getId())
                                                                         .applicationStatuses(Set.of(ApplicationStatus.DRAFT))
                                                                         .businessId(businessId)
                                                                         .submittedAfter(now.minusSeconds(1500))
                                                                         .submittedBefore(now.minusSeconds(500))
                                                                         .sortColumn("createdAt")
                                                                         .sortAsc(true)
                                                                         .pageIndex(0)
                                                                         .pageSize(10)
                                                                );
        assertThat(result.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });

        final Page<Application> resultWithoutBusinessIdFilter = adapterUnderTest.search(b -> b
                                                                                                       .registrationDetailTypes(Set.of(MarkType.RESPONSIBILITY_MARK))
                                                                                                       .businessPartnerId(bp1.getId())
                                                                                                       .applicationStatuses(Set.of(ApplicationStatus.DRAFT))
                                                                                                       .submittedAfter(now.minusSeconds(1500))
                                                                                                       .submittedBefore(now.minusSeconds(500))
                                                                                                       .sortColumn("createdAt")
                                                                                                       .sortAsc(true)
                                                                                                       .pageIndex(0)
                                                                                                       .pageSize(10)
                                                                                              );
        assertThat(resultWithoutBusinessIdFilter.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });
    }

    @Test
    void search_whenRegistrationDetailTypesFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.registrationDetailType(MarkType.RESPONSIBILITY_MARK).businessPartner(bp)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.registrationDetailType(LicenceType.ASSAYER_LICENCE).businessPartner(bp)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.registrationDetailType(MarkType.MELTERS_MARK).businessPartner(bp)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .registrationDetailTypes(Set.of(MarkType.RESPONSIBILITY_MARK, LicenceType.ASSAYER_LICENCE))
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId(), app2.getId());
    }

    @Test
    void search_whenBusinessPartnerIdFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp1)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp2)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .businessPartnerId(bp1.getId())
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId());
    }

    @Test
    void search_whenSubmittedBeforeFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var now = Instant.now();
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(2000))));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.plusSeconds(1000))));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .submittedBefore(now)
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId());
    }

    @Test
    void search_whenSubmittedAfterFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var now = Instant.now();
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(2000))));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.plusSeconds(1000))));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .submittedAfter(now)
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app2.getId());
    }

    @Test
    void search_whenBusinessIdFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp)));
        final String businessId = app1.getBusinessId();
        final Page<Application> result = adapterUnderTest.search(b -> b
                .businessId(businessId)
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));
        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId());
    }

    @Test
    void search_whenApplicationStatusesFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.DRAFT)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .applicationStatuses(Set.of(ApplicationStatus.DRAFT))
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId());
    }

    @Test
    void search_whenPagingAndSorting_thenResultsArePagedAndSortedCorrectly() {
        final var now = Instant.now();
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(5000))));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(3000))));
        final var app3 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(1000))));
        // Sort descending, page size 2, page 0
        final Page<Application> page0 = adapterUnderTest.search(b -> b
                .sortColumn("createdAt").sortAsc(false).pageIndex(0).pageSize(2));
        assertThat(page0.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app3.getId());
        }, application -> {
            assertThat(application.getId()).isEqualTo(app2.getId());
        });
        assertThat(page0.getTotalPages()).isEqualTo(2);
        assertThat(page0.getTotalElements()).isEqualTo(3);

        // Page 1
        final Page<Application> page1 = adapterUnderTest.search(b -> b
                .sortColumn("createdAt").sortAsc(false).pageIndex(1).pageSize(2));
        assertThat(page1.getContent()).satisfiesExactly(application -> {
            assertThat(application.getId()).isEqualTo(app1.getId());
        });
    }

    @Test
    void search_whenSortColumnIsNull_thenDefaultIsCreatedAt() {
        final var now = Instant.now();
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var appOld = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now.minusSeconds(10000))));
        final var appNew = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).createdAt(now)));

        // sortColumn is not set (null), should default to 'createdAt' ascending
        final Page<Application> result = adapterUnderTest.search(b -> b
                .businessPartnerId(bp.getId())
                .sortColumn(null)
                .sortAsc(true)
                .pageIndex(0)
                .pageSize(10));

        assertThat(result.getContent())
                .extracting(Application::getId)
                .containsExactly(appOld.getId(), appNew.getId());
    }

    @Test
    void search_whenBusinessIdIsBlank_thenFilterIsIgnored() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .businessId("")
                .businessPartnerId(bp.getId())
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId(), app2.getId());
    }

    @Test
    void search_whenBusinessPartnerIdIsBlank_thenFilterIsIgnored() {
        final var bp1 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var bp2 = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp1)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp2)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .businessPartnerId("")
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId).containsExactly(app1.getId(), app2.getId());
    }

    @Test
    void search_whenMultipleApplicationStatusesFilterSet_thenOnlyMatchingApplicationsReturned() {
        final var bp = storageHelper.store(BusinessPartnerGenerator.generate());
        final var app1 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED)));
        final var app2 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)));
        final var app3 = storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.FINAL_REWORK_REQUESTED)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.SUBMITTED)));
        storageHelper.store(ApplicationGenerator.generate(a -> a.businessPartner(bp).status(ApplicationStatus.APPROVED)));

        final Page<Application> result = adapterUnderTest.search(b -> b
                .applicationStatuses(Set.of(ApplicationStatus.CUSTOMER_REVIEW_REQUESTED, 
                                           ApplicationStatus.AWAITING_CUSTOMER_ACTION, 
                                           ApplicationStatus.FINAL_REWORK_REQUESTED))
                .sortColumn("createdAt").sortAsc(true).pageIndex(0).pageSize(10));

        assertThat(result.getContent()).extracting(Application::getId)
                .containsExactlyInAnyOrder(app1.getId(), app2.getId(), app3.getId());
    }

    @Test
    void deleteById_whenApplicationExists_thenDeleteApplication() {
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate());

        adapterUnderTest.deleteById(existingApplication.getId());

        final var deletedApplication = applicationRepository.findById(existingApplication.getId());
        assertThat(deletedApplication).isEmpty();
    }
}
