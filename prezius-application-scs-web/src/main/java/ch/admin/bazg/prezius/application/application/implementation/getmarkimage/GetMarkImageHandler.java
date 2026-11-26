package ch.admin.bazg.prezius.application.application.implementation.getmarkimage;

import ch.admin.bazg.prezius.application.application.ports.in.query.GetMarkImageQuery;
import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkImagePort;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class GetMarkImageHandler implements GetMarkImageQuery {

    private final GetMarkImagePort getMarkImagePort;

    @Override
    public MarkImage getMarkImage(final UUID applicationId) {
        return getMarkImagePort.getMarkImage(applicationId);
    }
}
