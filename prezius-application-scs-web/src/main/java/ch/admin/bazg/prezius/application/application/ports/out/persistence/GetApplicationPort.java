package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.Application;

import java.util.Optional;
import java.util.UUID;

public interface GetApplicationPort {

    Optional<Application> getById(UUID id);
}
