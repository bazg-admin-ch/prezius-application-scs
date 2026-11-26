package ch.admin.bazg.prezius.application.pact;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.AllowOverridePactUrl;
import au.com.dius.pact.provider.junitsupport.IgnoreNoPactsToVerify;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactBroker;
import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.ApplicationStatusHistoryJpaRepository;
import ch.admin.bazg.prezius.application.adapter.out.jpa.DocumentStatusTrackerJpaRepository;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.ApplicationStatusHistory;
import ch.admin.bazg.prezius.application.domain.persisted.MarkAttributes;
import ch.admin.bazg.prezius.application.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.DocumentStatusTracker;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReference;
import ch.admin.bazg.prezius.application.domain.persisted.RegistrationReferenceGenerator;
import ch.admin.bazg.prezius.application.domain.persisted.StorageHelper;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationStatus;
import ch.admin.bazg.prezius.application.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.application.domain.valueobject.DocumentGate;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.security.test.jws.JwsBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_DATAHUB;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_KAFKA;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_MESSAGESENDER;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.MOCK_REST_CLIENT;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.NOTIFICATION_MOCK;
import static ch.admin.bazg.prezius.application.common.mocks.MockProfiles.TEST;
import static ch.admin.bazg.prezius.application.domain.valueobject.MarkImageSourceType.UPLOAD;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
                "jeap.security.oauth2.resourceserver.authorization-server.issuer=" + JwsBuilder.DEFAULT_ISSUER,
                "jeap.security.oauth2.resourceserver.authorization-server.jwk-set-uri=http://localhost:8097/prezius-application/.well-known/jwks.json"
        }
)
@Import({JeapOAuth2IntegrationTestResourceConfiguration.class})
@ActiveProfiles({TEST, MOCK_MESSAGESENDER, MOCK_KAFKA, MOCK_REST_CLIENT, MOCK_DATAHUB, NOTIFICATION_MOCK})
@Provider("bazg-prezius-application-scs")
@PactBroker(enablePendingPacts = "false", providerBranch = "master")
@AllowOverridePactUrl // Allow externally specified pact url to override other consumer version selectors.
@IgnoreNoPactsToVerify // For providers that do not yet or no longer have a consumer. Remove annotation when at least one consumer pact is expected to be available.
@TestExecutionListeners(value = {TrustStorePropertyListener.class}, mergeMode = TestExecutionListeners.MergeMode.MERGE_WITH_DEFAULTS)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Sql(scripts = {"/cleanup.sql"}, executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class ApplicationPactProviderTest {

    @Autowired
    private StorageHelper storageHelper;

    @Autowired
    private ApplicationJpaRepository applicationRepository;

    @Autowired
    private DocumentStatusTrackerJpaRepository documentStatusTrackerRepository;

    @Autowired
    private ApplicationStatusHistoryJpaRepository applicationStatusHistoryRepository;

    private static final UUID MARK_IMAGE_REGISTRATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID REQUIRED_REGISTRATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @BeforeEach
    void setUp(final PactVerificationContext context) {
        // If there are no pacts there will be no context.
        if (context != null) {
            context.setTarget(new HttpTestTarget("localhost", 8097, "/"));
        }
    }

    // This will verify this provider against all the pacts defined in the pact broker for this provider
    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void testPacts(final PactVerificationContext context) {
        // If there are no pacts there will be no context.
        if (context != null) {
            context.verifyInteraction();
        }
    }

    // Some (most) interactions need the provider to be in a certain state for a successful test of the interaction. For each
    // such provider state a method needs to be provided that puts the provider in the required state. The state names defined
    // here and the state names used by the consumers in their interaction specifications must match, obviously.

    @State("An approved responsibility mark application with mark attributes exists with id 719df86e-eb0f-4d9a-933d-68460e71e9ab")
    void prepareApprovedApplicationWithMarkAttributes() {
        prepareApprovedApplication();
        final var application = applicationRepository.findById(UUID.fromString("719df86e-eb0f-4d9a-933d-68460e71e9ab")).orElseThrow();
        application.captureMarkAttributes(MarkAttributes.of("AB", "0012",
                List.of(UUID.fromString("6f1c2a54-3b7e-4d0a-9c1e-5a8d2b7e4f10")),
                List.of(UUID.fromString("1d469f8f-8063-4603-b46d-7a90dc5f673c"), UUID.fromString("d7a16050-260e-4f49-a541-5d5f788826be"))));
        applicationRepository.save(application);
    }

    @State("An approved responsibility mark application exists with id 719df86e-eb0f-4d9a-933d-68460e71e9ab")
    void prepareApprovedApplication() {
        final UUID applicationId = UUID.fromString("719df86e-eb0f-4d9a-933d-68460e71e9ab");
        final String businessPartnerId = "test-bp-pact";

        // Create and persist business partner
        final var businessPartner = storageHelper.store(BusinessPartnerGenerator.generate(bp -> bp.id(businessPartnerId)));

        // Create and persist registration reference
        final RegistrationReference registrationReference = RegistrationReferenceGenerator.generate(r -> r
                .businessPartner(businessPartner)
                .registrationDetailType(MarkType.RESPONSIBILITY_MARK));
        ReflectionTestUtils.setField(registrationReference, "registrationId", MARK_IMAGE_REGISTRATION_ID);
        storageHelper.store(registrationReference);

        final var application = ApplicationGenerator.generate(app -> app
                                                                      .registrationDetailType(MarkType.RESPONSIBILITY_MARK)
                                                                      .status(ApplicationStatus.APPROVED)
                                                                      .applicationType(ApplicationType.NEW_REGISTRATION)
                                                                      .businessPartner(businessPartner)
                                                                      .markImageSourceRegistration(registrationReference)
                                                                      .requiredRegistrationId(REQUIRED_REGISTRATION_ID)
                                                                      .subjectRegistrationId(UUID.fromString("00000000-0000-0000-0000-000000000099"))
                                                                      .createdAt(Instant.now().minusSeconds(86400)) // 1 day ago
                                                                      .modifiedAt(Instant.now())
                                                                      .businessActivity("Some business activity")
                                                                      .markImageSourceType(UPLOAD)
                                                                      .paidAt(Instant.now().minusSeconds(3600)) // 1 hour ago
                                                             );
        ReflectionTestUtils.setField(application, "id", applicationId);
        ReflectionTestUtils.setField(application, "subjectRegistrationId", UUID.fromString("00000000-0000-0000-0000-000000000099"));
        ReflectionTestUtils.setField(application, "requiredRegistrationId", REQUIRED_REGISTRATION_ID);

        // Persist application
        final var savedApplication = applicationRepository.save(application);

        // Create three document status trackers
        // Two in SUBMISSION gate
        final var tracker1 = DocumentStatusTracker.createNew(savedApplication, DocumentType.EXTRACT_OF_COMMERCIAL_REGISTER, DocumentGate.SUBMISSION);
        tracker1.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerRepository.save(tracker1);

        final var tracker2 = DocumentStatusTracker.createNew(savedApplication, DocumentType.MARK_IMAGE, DocumentGate.SUBMISSION);
        tracker2.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerRepository.save(tracker2);

        // One in APPROVAL gate
        final var tracker3 = DocumentStatusTracker.createNew(savedApplication, DocumentType.PHYSICAL_MARK_IMAGE, DocumentGate.APPROVAL);
        tracker3.trackNewUpload(UUID.randomUUID());
        documentStatusTrackerRepository.save(tracker3);

        // Create status history for the lifecycle
        // 1. DRAFT (initial state)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.DRAFT)
                                                                        .changedAt(Instant.now().minusSeconds(86400))
                                                                        .comment("Application created")
                                                                        .build());

        // 2. SUBMITTED (after documents uploaded)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.SUBMITTED)
                                                                        .changedAt(Instant.now().minusSeconds(80000))
                                                                        .comment(null)
                                                                        .build());

        // 3. AWAITING_CUSTOMER_ACTION (after employee review)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.AWAITING_CUSTOMER_ACTION)
                                                                        .changedAt(Instant.now().minusSeconds(70000))
                                                                        .comment(null)
                                                                        .build());

        // 4. AWAITING_PAYMENT (after customer submits for approval)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.AWAITING_PAYMENT)
                                                                        .changedAt(Instant.now().minusSeconds(60000))
                                                                        .comment(null)
                                                                        .build());

        // 5. READY_FOR_APPROVAL (after payment)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.READY_FOR_APPROVAL)
                                                                        .changedAt(Instant.now().minusSeconds(50000))
                                                                        .comment(null)
                                                                        .build());

        // 6. APPROVED (final state)
        applicationStatusHistoryRepository.save(ApplicationStatusHistory.builder()
                                                                        .id(UUID.randomUUID())
                                                                        .application(savedApplication)
                                                                        .status(ApplicationStatus.APPROVED)
                                                                        .changedAt(Instant.now())
                                                                        .comment(null)
                                                                        .build());
    }
}
