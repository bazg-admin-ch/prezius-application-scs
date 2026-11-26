package ch.admin.bazg.prezius.application.application.ports.out.persistence;

import java.util.UUID;

public interface DeleteApplicationPort {

    void deleteById(UUID id);
}
