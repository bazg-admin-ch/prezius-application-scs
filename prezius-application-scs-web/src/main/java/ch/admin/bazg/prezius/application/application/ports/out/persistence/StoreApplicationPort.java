package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import ch.admin.bazg.prezius.application.domain.persisted.Application;

public interface StoreApplicationPort {

    Application store(Application application);
}
