package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.CancelApplicationUseCase;
import ch.admin.bazg.prezius.application.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.event.application.AuditCaseCanceledReference;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEventReferences;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusAuditCaseCanceledEventAdapterTest {

    @Mock
    private CancelApplicationUseCase cancelApplicationUseCase;

    @InjectMocks
    private PreziusAuditCaseCanceledEventAdapter adapterUnderTest;

    @Test
    void givenAuditCaseCanceledEvent_whenProcess_thenCancelsApplicationAsSystem() {
        final UUID applicationId = UUID.randomUUID();
        final PreziusAuditCaseCanceledEvent event = newEvent(applicationId.toString());

        adapterUnderTest.process(event);

        final ArgumentCaptor<CancelApplicationUseCase.Input> inputCaptor =
                ArgumentCaptor.forClass(CancelApplicationUseCase.Input.class);
        verify(cancelApplicationUseCase).cancel(inputCaptor.capture());
        final CancelApplicationUseCase.Input input = inputCaptor.getValue();
        assertThat(input.applicationId()).isEqualTo(applicationId);
        assertThat(input.authenticatedActorType()).isEqualTo(ActorType.SYSTEM);
        assertThat(input.cancelReason()).isEqualTo(CancelApplicationUseCase.AUDIT_CANCELED_REASON);
        assertThat(input.expired()).isFalse();
        assertThat(input.throwErrorIfApplicationNotFound()).isFalse();
        assertThat(input.allowedTypes()).isNull();
    }

    @Test
    void givenAuditCaseCanceledEventWithoutApplication_whenProcess_thenDoesNotCancelApplication() {
        final PreziusAuditCaseCanceledEvent event = newEvent(null);

        adapterUnderTest.process(event);

        verifyNoInteractions(cancelApplicationUseCase);
    }

    private static PreziusAuditCaseCanceledEvent newEvent(final String applicationId) {
        final PreziusAuditCaseCanceledEvent event = mock();
        final AuditCaseCanceledReference auditCaseReference = mock();
        final PreziusAuditCaseCanceledEventReferences references = mock();
        when(auditCaseReference.getApplicationId()).thenReturn(applicationId);
        when(references.getAuditCaseReference()).thenReturn(auditCaseReference);
        when(event.getReferences()).thenReturn(references);
        return event;
    }
}
