package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.application.ports.out.persistence.DeleteApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.GetApplicationPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.SearchApplicationsPort;
import ch.admin.bazg.prezius.application.application.ports.out.persistence.StoreApplicationPort;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.Application_;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartner_;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Transactional
class ApplicationJpaAdapter implements GetApplicationPort, StoreApplicationPort, SearchApplicationsPort, DeleteApplicationPort {

    private final ApplicationJpaRepository applicationJpaRepository;

    @Override
    @TransactionalReadReplica
    public Optional<Application> getById(final UUID id) {
        return applicationJpaRepository.findById(id);
    }

    @Override
    public Application store(final Application application) {
        return applicationJpaRepository.save(application);
    }

    @SuppressWarnings("java:S2230")
    @Override
    @TransactionalReadReplica
    public Page<Application> search(final Function<Input.InputBuilder, Input.InputBuilder> searchInput) {
        final var input = searchInput.apply(Input.builder()).build();
        final var specification = applicationSpecification(input);
        final var pageable = applicationPageable(input);
        return applicationJpaRepository.findAll(specification, pageable);
    }

    @Override
    public void deleteById(final UUID id) {
        applicationJpaRepository.deleteById(id);
    }

    private Specification<Application> applicationSpecification(final Input input) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();

            if (input.registrationDetailTypes() != null) {
                predicates = cb.and(predicates, root.get("registrationDetailType").in(input.registrationDetailTypes()));
            }
            if (input.businessPartnerId() != null && !input.businessPartnerId().isBlank()) {
                predicates = cb.and(predicates, cb.equal(root.get(Application_.businessPartner).get(BusinessPartner_.id), input.businessPartnerId()));
            }
            if (input.submittedBefore() != null) {
                predicates = cb.and(predicates, cb.lessThan(root.get(Application_.createdAt), input.submittedBefore()));
            }
            if (input.submittedAfter() != null) {
                predicates = cb.and(predicates, cb.greaterThan(root.get(Application_.createdAt), input.submittedAfter()));
            }
            if (input.businessId() != null && !input.businessId().isBlank()) {
                predicates = cb.and(predicates, cb.equal(root.get(Application_.businessId), input.businessId()));
            }
            if (input.applicationStatuses() != null) {
                predicates = cb.and(predicates, root.get(Application_.status).in(input.applicationStatuses()));
            }
            if (input.applicationTypes() != null) {
                predicates = cb.and(predicates, root.get(Application_.applicationType).in(input.applicationTypes()));
            }
            return predicates;
        };
    }


    private Pageable applicationPageable(final Input input) {
        final var sortColumn = input.sortColumn() != null ? input.sortColumn() : "createdAt";
        return PageRequest.of(input.pageIndex(), input.pageSize())
                .withSort(input.sortAsc() ? Direction.ASC : Direction.DESC, sortColumn);
    }
}
