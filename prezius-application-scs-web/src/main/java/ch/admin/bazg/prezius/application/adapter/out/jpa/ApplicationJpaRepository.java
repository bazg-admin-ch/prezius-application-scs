package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.domain.persisted.Application;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationJpaRepository extends JpaRepository<Application, UUID> {

    @EntityGraph(attributePaths = {"businessPartner"})
    Page<Application> findAll(Specification<Application> specification, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"businessPartner", "applicationStatusHistory"})
    Optional<Application> findById(UUID uuid);
}
