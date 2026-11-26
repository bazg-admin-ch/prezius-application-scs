package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;

import java.util.UUID;

public interface GetRegistrationReferenceQuery {
    RegistrationReference getById(UUID registrationId);
}
