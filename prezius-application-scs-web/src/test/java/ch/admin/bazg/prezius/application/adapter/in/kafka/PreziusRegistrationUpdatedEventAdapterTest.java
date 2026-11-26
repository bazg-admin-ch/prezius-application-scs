package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusRegistrationUpdatedEventGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.verify;

@ExtendWith(AvroWhitelistExtension.class)
@ExtendWith(MockitoExtension.class)
class PreziusRegistrationUpdatedEventAdapterTest {

    private final PreziusRegistrationUpdatedEventGenerator generator = new PreziusRegistrationUpdatedEventGenerator();

    @Mock
    private SynchronizeRegistrationReferenceUseCase synchronizeRegistrationReferenceUseCase;
    @InjectMocks
    private PreziusRegistrationUpdatedEventAdapter adapterUnderTest;

    @Test
    void whenReceiveEvent_thenCallUseCase() {
        final var registrationId = UUID.randomUUID();

        adapterUnderTest.process(this.generator.generate(registrationId));

        final var captor = forClass(SynchronizeRegistrationReferenceUseCase.Input.class);
        verify(synchronizeRegistrationReferenceUseCase).process(captor.capture());
        assertThat(captor.getValue().registrationId()).isEqualTo(registrationId);
        assertThat(captor.getValue().createdByApplicationId()).isNull();
        assertThat(captor.getValue().isPrimaryRegistration()).isFalse();
    }
}