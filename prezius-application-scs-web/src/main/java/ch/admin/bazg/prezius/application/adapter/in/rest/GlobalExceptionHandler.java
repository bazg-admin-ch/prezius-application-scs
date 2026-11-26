package ch.admin.bazg.prezius.application.adapter.in.rest;

import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;
import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;
import ch.admin.bazg.prezius.common.exceptions.PreziusValidationException;
import ch.admin.bit.jeap.starter.application.web.FrontendRouteRedirectExceptionHandler;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.io.IOException;
import java.util.Set;

@ControllerAdvice
@Slf4j
class GlobalExceptionHandler extends FrontendRouteRedirectExceptionHandler {

    private static final String REST_CALL_EXCEPTION_MESSAGE = "REST call error: ";
    private static final Set<String> DEFINITELY_NOT_FRONTEND_PATH_PREFIXES = Set.of("api",
                                                                                    "actuator",
                                                                                    "swagger-ui",
                                                                                    "ui-api",
                                                                                    "public-api",
                                                                                    "devops-api",
                                                                                    "test-api",
                                                                                    ".well-known"
                                                                                   );

    public GlobalExceptionHandler() {
        super(DEFINITELY_NOT_FRONTEND_PATH_PREFIXES);
    }

    @ExceptionHandler(value = {EntityNotFoundException.class})
    public ResponseEntity<Object> handleEntityNotFoundException(final EntityNotFoundException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(value = {PreziusNotFoundException.class})
    public ResponseEntity<Object> handlePreziusNotFoundException(final PreziusNotFoundException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(value = {PreziusBusinessLogicException.class})
    public ResponseEntity<Object> handlePreziusBusinessLogicException(final PreziusBusinessLogicException exception) {
        log.info(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(exception.getMessage());
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<Void> handleIoException(final IOException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.internalServerError().build();
    }

    @ExceptionHandler(value = {AccessDeniedException.class})
    public ResponseEntity<Object> handleAccessDeniedException(final AccessDeniedException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(value = {PreziusAccessDeniedException.class})
    public ResponseEntity<Object> handlePreziusAccessDeniedException(final PreziusAccessDeniedException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(exception.getMessage());
    }

    @ExceptionHandler(value = {ConstraintViolationException.class})
    public ResponseEntity<Object> handleException(final ConstraintViolationException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    @ExceptionHandler(value = {PreziusValidationException.class})
    public ResponseEntity<Object> handleException(final PreziusValidationException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    @ExceptionHandler(value = {IllegalArgumentException.class})
    public ResponseEntity<Object> handleException(final IllegalArgumentException exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.badRequest().body(exception.getMessage());
    }

    @ExceptionHandler(value = {Exception.class})
    public ResponseEntity<Object> handleException(final Exception exception) {
        log.error(REST_CALL_EXCEPTION_MESSAGE + exception.getMessage(), exception);
        return ResponseEntity.internalServerError().body(exception.getMessage());
    }

}
