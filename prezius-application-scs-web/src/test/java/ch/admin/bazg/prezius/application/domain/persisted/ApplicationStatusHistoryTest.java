package ch.admin.bazg.prezius.application.domain.persisted;

import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import lombok.Cleanup;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ApplicationStatusHistoryTest {

    @Test
    void testCreateNew() {
        final ApplicationStatus status = ApplicationStatus.CUSTOMER_REVIEW_REQUESTED;
        final Application app = ApplicationGenerator.generate(a -> a.status(status));
        final Instant fixedInstantNow = Instant.parse("2025-01-01T12:00:00Z");
        @Cleanup
        final MockedStatic<Instant> mockedStatic = Mockito.mockStatic(Instant.class, Mockito.CALLS_REAL_METHODS);
        mockedStatic.when(Instant::now).thenReturn(fixedInstantNow);
        final String comment = "a test comment or whatever";

        final ApplicationStatusHistory history = ApplicationStatusHistory.createNew(app, comment);

        assertNotNull(history.getId());
        assertThat(history.getApplication()).isEqualTo(app);
        assertThat(history.getStatus()).isEqualTo(status);
        assertThat(history.getChangedAt()).isEqualTo(fixedInstantNow);
        assertThat(history.getComment()).isEqualTo(comment);
    }
}