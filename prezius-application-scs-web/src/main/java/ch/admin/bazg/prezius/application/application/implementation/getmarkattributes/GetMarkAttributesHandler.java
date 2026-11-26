package ch.admin.bazg.prezius.application.application.implementation.getmarkattributes;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkAttributesQuery;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkAttributesPort;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class GetMarkAttributesHandler implements GetMarkAttributesQuery {

    private final GetMarkAttributesPort getMarkAttributesPort;

    @Override
    public List<TranslatedMarkAttribute> getMarkFrames() {
        return getMarkAttributesPort.getMarkFrames();
    }

    @Override
    public List<TranslatedMarkAttribute> getMarkDescriptors() {
        return getMarkAttributesPort.getMarkDescriptors();
    }
}
