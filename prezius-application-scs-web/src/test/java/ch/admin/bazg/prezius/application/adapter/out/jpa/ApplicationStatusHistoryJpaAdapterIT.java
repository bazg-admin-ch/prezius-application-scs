package ch.admin.bazg.prezius.application.adapter.out.jpa;

import ch.admin.bazg.prezius.application.common.ITBase;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ApplicationStatusHistoryJpaAdapterIT extends ITBase {

    private final ApplicationStatusHistoryJpaAdapter adapterUnderTest;
    private final ApplicationStatusHistoryJpaRepository applicationStatusHistoryJpaRepository;

    @Test
    void store_persistsEntity() {
        final var existingApplication = storageHelper.store(ApplicationGenerator.generate());
        final ApplicationStatusHistory newStatusHistory = ApplicationStatusHistory.createNew(existingApplication, "test");

        final ApplicationStatusHistory storedApplicationStatusHistory = adapterUnderTest.store(newStatusHistory);

        assertThat(applicationStatusHistoryJpaRepository.findById(storedApplicationStatusHistory.getId()))
                .get()
                .satisfies(applicationStatusHistory -> {
                    assertThat(applicationStatusHistory.getId()).isEqualTo(storedApplicationStatusHistory.getId());
                    assertThat(applicationStatusHistory.getApplication().getId()).isEqualTo(existingApplication.getId());
                    assertThat(applicationStatusHistory.getComment()).isEqualTo("test");
                });
    }
}
