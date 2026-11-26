package ch.admin.bazg.prezius.application.adapter.out.rest.register;

import ch.admin.bazg.prezius.application.application.ports.out.external.GetExternalRegistrationReferencePort;
import ch.admin.bazg.prezius.register.publicapi.client.api.GetRegistrationPublicApiApi;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class RegisterApiRestAdapter implements GetExternalRegistrationReferencePort {

    private final GetRegistrationPublicApiApi getRegistrationPublicApiApi;
    private final GetRegistrationReferenceResponseMapper responseMapper;

    @Override
    @Retryable
    public Output getById(final UUID registrationId) {
        final var responseDto = getRegistrationPublicApiApi.getRegistrationById(registrationId);
        return responseMapper.toOutput(responseDto);
    }
}
