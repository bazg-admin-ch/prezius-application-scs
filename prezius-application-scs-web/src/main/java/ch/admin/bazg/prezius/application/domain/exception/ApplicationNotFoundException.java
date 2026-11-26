package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class ApplicationNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Application with id %s not found";

    public ApplicationNotFoundException(final UUID id) {
        super(MESSAGE.formatted(id));
    }
}