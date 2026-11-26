package ch.admin.bazg.prezius.application.adapter.out.rest.register;

import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkAttributesPort;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import ch.admin.bazg.prezius.register.publicapi.client.api.MarkDescriptorsApi;
import ch.admin.bazg.prezius.register.publicapi.client.api.MarkFramesApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class RegisterMarkAttributesRestAdapter implements GetMarkAttributesPort {

    private final MarkFramesApi markFramesApi;
    private final MarkDescriptorsApi markDescriptorsApi;
    private final RegisterMarkAttributesMapper mapper;

    @Override
    public List<TranslatedMarkAttribute> getMarkFrames() {
        return mapper.toAttributes(markFramesApi.getMarkFrames());
    }

    @Override
    public List<TranslatedMarkAttribute> getMarkDescriptors() {
        return mapper.toAttributes(markDescriptorsApi.getMarkDescriptors());
    }
}
