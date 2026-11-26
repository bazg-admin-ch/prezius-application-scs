package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.function.UnaryOperator;

public class ApplicationStatusHistoryGenerator {
    public static ApplicationStatusHistory generate() {
        return generate(null, ApplicationStatus.SUBMITTED);
    }

    public static ApplicationStatusHistory generate(final UnaryOperator<ApplicationStatusHistory.ApplicationStatusHistoryBuilder> decorator, final ApplicationStatus status) {
        final ApplicationStatusHistory.ApplicationStatusHistoryBuilder builder = ApplicationStatusHistory
                .builder()
                .id(UUID.randomUUID())
                .status(status)
                .changedAt(Instant.now().truncatedTo(ChronoUnit.SECONDS));
        if (decorator != null) {
            return decorator.apply(builder).build();
        }
        return builder.build();
    }
}

