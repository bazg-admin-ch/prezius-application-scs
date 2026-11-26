package ch.admin.bazg.prezius.application.application.implementation.lifecycle;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.DeleteDraftApplicationUseCase;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationCannotBeDeletedException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotFoundException;
import ch.admin.bazg.prezius.application.domain.exception.ApplicationNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.application.domain.persisted.Application;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DeleteApplicationHandlerIT extends ITBase {

    private final DeleteApplicationHandler handlerUnderTest;

    @MockitoBean
    private final PublishTransactionalEventsPort publishTransactionalEventsPort;

    @Test
    void whenApplicationExistsAndBpIsAllowedANdStatusIsDraft_thenDeleteApplication() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        handlerUnderTest.process(new DeleteDraftApplicationUseCase.Input(existingApplication.getId(), existingBusinessPartner.getId()));

        final var deletedApplication = applicationRepository.findById(existingApplication.getId());
        assertThat(deletedApplication).isEmpty();
    }

    @Test
    void whenApplicationDoesNotExist_thenThrowApplicationNotFoundException() {
        final var applicationId = UUID.randomUUID();
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());

        final var thrownException = assertThrows(ApplicationNotFoundException.class, () ->
                handlerUnderTest.process(new DeleteDraftApplicationUseCase.Input(applicationId, existingBusinessPartner.getId())));
        assertThat(thrownException.getMessage()).contains(applicationId.toString());
    }

    @Test
    void whenBpIsNotAllowed_thenThrowApplicationNotOwnedByBusinessPartnerException() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));
        final String fakeBusinessPartnerId = "bpId";

        final var thrownException = assertThrows(ApplicationNotOwnedByBusinessPartnerException.class, () ->
                handlerUnderTest.process(new DeleteDraftApplicationUseCase.Input(existingApplication.getId(), fakeBusinessPartnerId)));
        assertThat(thrownException.getMessage()).contains(  existingApplication.getId().toString(),
                                                            existingBusinessPartner.getId(),
                                                            fakeBusinessPartnerId);
    }

    @ParameterizedTest
    @EnumSource(value = ApplicationStatus.class, names = { "DRAFT" }, mode = EnumSource.Mode.EXCLUDE)
    void whenStatusIsNotDraft_thenThrowApplicationCannotBeDeletedException(final ApplicationStatus status) {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(status)));

        final var thrownException = assertThrows(ApplicationCannotBeDeletedException.class, () ->
                handlerUnderTest.process(new DeleteDraftApplicationUseCase.Input(existingApplication.getId(), existingBusinessPartner.getId())));
        assertThat(thrownException.getMessage()).contains(  existingApplication.getId().toString());
    }

    @Test
    void whenDeleteApplication_thenEventIsPublished() {
        final var existingBusinessPartner = storageHelper.store(BusinessPartnerGenerator.generate());
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate(application -> application
                .businessPartner(existingBusinessPartner)
                .status(ApplicationStatus.DRAFT)));

        handlerUnderTest.process(new DeleteDraftApplicationUseCase.Input(existingApplication.getId(), existingBusinessPartner.getId()));

        verify(publishTransactionalEventsPort).publishApplicationDeletedEvent(any(Application.class));
    }
}
