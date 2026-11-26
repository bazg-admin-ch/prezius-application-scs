package ch.admin.bazg.prezius.application.adapter.out.rest.register;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.application.common.PactConsumerBaseTest;
import ch.admin.bazg.prezius.application.domain.valueobject.TranslatedMarkAttribute;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bit.jeap.messaging.transactionaloutbox.messaging.OutboxMessagingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.OutboxConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.scheduling.OutboxSchedulingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.transaction.OutboxTransactionConfig;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.time.LocalDate;
import java.util.UUID;

import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonBody;
import static au.com.dius.pact.consumer.dsl.LambdaDsl.newJsonArray;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(PactConsumerTestExt.class)
@EnableAutoConfiguration(exclude = {
        OutboxSchedulingConfig.class,
        OutboxTransactionConfig.class,
        OutboxMessagingConfig.class,
        OutboxConfig.class
})
@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-register-scs")
@SuppressWarnings({"ConstantConditions", "SpringJavaInjectionPointsAutowiringInspection"})
class PreziusRegisterRestApiConsumerPactTest extends PactConsumerBaseTest {

    private static final String PROVIDER = "bazg-prezius-register-scs";
    private static final String API_PATH = "/prezius-register";
    private static final UUID REGISTRATION_ID = UUID.fromString("c24b0d48-b159-4c8a-8b18-ede81cee3752");
    @Autowired
    private RegisterApiRestAdapter registerApiRestAdapter;
    @Autowired
    private RegisterMarkAttributesRestAdapter markAttributesRestAdapter;
    @Autowired
    private MockJeapOAuth2RestClientBuilderFactory mockRestClientBuilderFactory;

    private String registrationReadToken;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final SemanticApplicationRole semanticApplicationRoleRegistrationRead = SemanticApplicationRole.builder()
                                                                                                       .system("prezius")
                                                                                                       .resource("registration")
                                                                                                       .operation("read")
                                                                                                       .build();

        this.registrationReadToken = jwsBuilderFactory.createValidForFixedLongPeriodBuilder("prezius-client", JeapAuthenticationContext.SYS)
                                                      .withUserRoles(semanticApplicationRoleRegistrationRead)
                                                      .build().serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    V4Pact getById(final PactBuilder builder) {
        final String path = API_PATH + "/public-api/registrations/" + REGISTRATION_ID;

        return builder
                .given("A markRegistration with id c24b0d48-b159-4c8a-8b18-ede81cee3752 is present")
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                                                         .withRequest(httpRequestBuilder -> httpRequestBuilder
                                                                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrationReadToken)
                                                                 .method(HttpMethod.GET.name())
                                                                 .path(path))
                                                         .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                                                                  .status(200)
                                                                                  .header("content-type", "application/json")
                                                                                  .body(newJsonBody(body -> body
                                                                                                            .uuid("id", REGISTRATION_ID)
                                                                                                            .stringType("businessId", "PMRM-000368")
                                                                                                            .stringType("detailType", MarkType.RESPONSIBILITY_MARK.name())
                                                                                                            .stringType("status", "ACTIVE")
                                                                                                            .stringType("businessPartnerId", "BP6575")
                                                                                                            .date("appliedOn", "yyyy-MM-dd", LocalDate.of(2025, 6, 1))
                                                                                                            .date("registeredOn", "yyyy-MM-dd", LocalDate.of(2025, 7, 2))
                                                                                                            .date("expiresOn", "yyyy-MM-dd", LocalDate.of(2026, 9, 4))
                                                                                                   ).build())
                                                                         )
                                                )
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getById")
    void whenRegistrationExists_thenReturn() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(registrationReadToken);

        final var output = registerApiRestAdapter.getById(REGISTRATION_ID);

        assertThat(output).isNotNull();
        assertThat(output.registrationId()).isEqualTo(REGISTRATION_ID);
        assertThat(output.active()).isTrue();
        assertThat(output.businessId()).isEqualTo("PMRM-000368");
        assertThat(output.businessPartnerId()).isEqualTo("BP6575");
        assertThat(output.registrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
        assertThat(output.appliedOn()).isEqualTo(LocalDate.of(2025, 6, 1));
        assertThat(output.registeredOn()).isEqualTo(LocalDate.of(2025, 7, 2));
        assertThat(output.expiresOn()).isEqualTo(LocalDate.of(2026, 9, 4));
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    V4Pact getMarkFrames(final PactBuilder builder) {
        return markAttributesPact(builder, "mark-frames",
                "A MarkFrame is present",
                new TranslatedMarkAttribute(UUID.fromString("6f1c2a54-3b7e-4d0a-9c1e-5a8d2b7e4f10"), "rund", "round", "rond", "rotondo"));
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    V4Pact getMarkDescriptors(final PactBuilder builder) {
        return markAttributesPact(builder, "mark-descriptors",
                "A MarkDescriptor is present",
                new TranslatedMarkAttribute(UUID.fromString("1d469f8f-8063-4603-b46d-7a90dc5f673c"), "Baum", "tree", "arbre", "albero"));
    }

    @Test
    @PactTestFor(pactMethod = "getMarkFrames")
    void givenFramesExist_whenGettingMarkFrames_thenReturnsTranslatedList() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(registrationReadToken);

        assertThat(markAttributesRestAdapter.getMarkFrames()).containsExactly(
                new TranslatedMarkAttribute(UUID.fromString("6f1c2a54-3b7e-4d0a-9c1e-5a8d2b7e4f10"), "rund", "round", "rond", "rotondo"));
    }

    @Test
    @PactTestFor(pactMethod = "getMarkDescriptors")
    void givenDescriptorsExist_whenGettingMarkDescriptors_thenReturnsTranslatedList() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(registrationReadToken);

        assertThat(markAttributesRestAdapter.getMarkDescriptors()).containsExactly(
                new TranslatedMarkAttribute(UUID.fromString("1d469f8f-8063-4603-b46d-7a90dc5f673c"), "Baum", "tree", "arbre", "albero"));
    }

    private V4Pact markAttributesPact(final PactBuilder builder, final String endpoint,
                                    final String providerState, final TranslatedMarkAttribute attribute) {
        final String path = API_PATH + "/public-api/" + endpoint;
        return builder.given(providerState)
                .expectsToReceiveHttpInteraction("A GET request to " + path, interaction -> interaction
                        .withRequest(request -> request
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + registrationReadToken)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(response -> response
                                .status(200)
                                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                                .body(newJsonArray(array -> array.object(item -> item
                                        .uuid("id", attribute.id())
                                        .stringType("de", attribute.de())
                                        .stringType("en", attribute.en())
                                        .stringType("fr", attribute.fr())
                                        .stringType("it", attribute.it()))).build())))
                .toPact();
    }
}
