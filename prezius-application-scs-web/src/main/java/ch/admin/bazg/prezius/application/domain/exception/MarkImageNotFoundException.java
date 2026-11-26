package ch.admin.bazg.prezius.application.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class MarkImageNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Mark image of application %s not found";

    public MarkImageNotFoundException(final UUID applicationId) {
        super(MESSAGE.formatted(applicationId));
    }
}
