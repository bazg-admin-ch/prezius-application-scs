package ch.admin.bazg.prezius.application.common;

import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationStatusHistoryJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.DocumentStatusTrackerJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.RegistrationReferenceJpaRepository;
import ch.admin.bazg.prezius.application.common.mocks.ITMockConfiguration;
import ch.admin.bazg.prezius.application.domain.persisted.StorageHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_DATAHUB;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_MESSAGESENDER;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_REST_CLIENT;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.NOTIFICATION_MOCK;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;

@ActiveProfiles({TEST, MOCK_MESSAGESENDER, NOTIFICATION_MOCK, MOCK_DATAHUB, MOCK_REST_CLIENT})
@SpringBootTest(classes = ITMockConfiguration.class,
                properties = {"kafka.enabled=false"})
@Sql(scripts = {"/cleanup.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public abstract class ITBase {

    @Autowired
    protected StorageHelper storageHelper;
    @Autowired
    protected BusinessPartnerRepository businessPartnerRepository;
    @Autowired
    protected ApplicationJpaRepository applicationRepository;
    @Autowired
    protected RegistrationReferenceJpaRepository registrationReferenceRepository;
    @Autowired
    protected DocumentStatusTrackerJpaRepository documentStatusTrackerJpaRepository;
    @Autowired
    protected ApplicationStatusHistoryJpaRepository applicationStatusHistoryJpaRepository;


}
