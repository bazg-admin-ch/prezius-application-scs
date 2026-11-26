package ch.admin.bazg.prezius.application.application.ports.in.query;

import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface GetMarkImageQuery {

    MarkImage getMarkImage(@NotNull UUID applicationId);
}
