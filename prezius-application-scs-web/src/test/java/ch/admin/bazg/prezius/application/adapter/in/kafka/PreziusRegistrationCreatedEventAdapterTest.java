package ch.admin.bazg.prezius.application.adapter.in.kafka;

import ch.admin.bazg.prezius.application.application.ports.in.usecase.SynchronizeRegistrationReferenceUseCase;
import ch.admin.bazg.prezius.application.common.AvroWhitelistExtension;
import ch.admin.bazg.prezius.application.common.event.PreziusRegistrationCreatedEventGenerator;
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
class PreziusRegistrationCreatedEventAdapterTest {

    private final PreziusRegistrationCreatedEventGenerator generator = new PreziusRegistrationCreatedEventGenerator();

    @Mock
    private SynchronizeRegistrationReferenceUseCase synchronizeRegistrationReferenceUseCase;
    @InjectMocks
    private PreziusRegistrationCreatedEventAdapter adapterUnderTest;

    @Test
    void whenReceiveEventWithoutApplicationLink_thenCallUseCaseWithNoApplicationId() {
        final var registrationId = UUID.randomUUID();

        adapterUnderTest.process(this.generator.generate(registrationId));

        final var captor = forClass(SynchronizeRegistrationReferenceUseCase.Input.class);
        verify(synchronizeRegistrationReferenceUseCase).process(captor.capture());
        final var input = captor.getValue();
        assertThat(input.registrationId()).isEqualTo(registrationId);
        assertThat(input.createdByApplicationId()).isNull();
        assertThat(input.isPrimaryRegistration()).isFalse();
    }

    @Test
    void whenReceiveEventWithApplicationLink_thenCallUseCaseWithApplicationId() {
        final var registrationId = UUID.randomUUID();
        final var applicationId = UUID.randomUUID();

        adapterUnderTest.process(this.generator.generate(registrationId, applicationId, true));

        final var captor = forClass(SynchronizeRegistrationReferenceUseCase.Input.class);
        verify(synchronizeRegistrationReferenceUseCase).process(captor.capture());
        final var input = captor.getValue();
        assertThat(input.registrationId()).isEqualTo(registrationId);
        assertThat(input.createdByApplicationId()).isEqualTo(applicationId);
        assertThat(input.isPrimaryRegistration()).isTrue();
    }
}