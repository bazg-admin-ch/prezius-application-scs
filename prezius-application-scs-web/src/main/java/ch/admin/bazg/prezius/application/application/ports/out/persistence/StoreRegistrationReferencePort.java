package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;

public interface StoreRegistrationReferencePort {

    RegistrationReference store(RegistrationReference registrationReference);
}
