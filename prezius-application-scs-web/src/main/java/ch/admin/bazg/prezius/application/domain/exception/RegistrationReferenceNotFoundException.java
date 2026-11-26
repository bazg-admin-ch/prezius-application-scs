package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class RegistrationReferenceNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "RegistrationReference with id %s not found";

    public RegistrationReferenceNotFoundException(final UUID id) {
        super(MESSAGE.formatted(id));
    }
}