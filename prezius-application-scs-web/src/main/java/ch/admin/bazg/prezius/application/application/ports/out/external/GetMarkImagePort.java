package ch.admin.bazg.prezius.application.application.ports.out.external;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;

import java.util.UUID;

public interface GetMarkImagePort {

    MarkImage getMarkImage(UUID applicationId);
}
