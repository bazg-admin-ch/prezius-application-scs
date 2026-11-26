package ch.admin.bazg.prezius.application.adapter.out.rest.input;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.application.common.PactConsumerBaseTest;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-input-scs")
@SuppressWarnings({"ConstantConditions", "SpringJavaInjectionPointsAutowiringInspection"})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class InputPactConsumerTest extends PactConsumerBaseTest {

    private static final String PROVIDER = "bazg-prezius-input-scs";
    private static final UUID APPLICATION_ID = UUID.fromString("a3b5c7d9-e1f2-4a5b-8c9d-0e1f2a3b4c5d");
    private static final String API_PATH = "/prezius-input/public-api/documents/%s/MARK_IMAGE/files/last";
    private static final byte[] MARK_IMAGE_BYTES = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47};

    private final InputRestApiAdapter inputRestApiAdapter;
    private final MockJeapOAuth2RestClientBuilderFactory mockRestClientBuilderFactory;

    private String token;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final SemanticApplicationRole applicationDocumentRead = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("application-document")
                .operation("read")
                .build();

        token = jwsBuilderFactory
                .createValidForFixedLongPeriodBuilder("prezius-application-service", JeapAuthenticationContext.SYS)
                .withUserRoles(applicationDocumentRead)
                .build().serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    V4Pact getMarkImage(final PactBuilder builder) {
        final String path = API_PATH.formatted(APPLICATION_ID);

        return builder
                .given("A mark image exists for application " + APPLICATION_ID)
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                        .withRequest(httpRequestBuilder -> httpRequestBuilder
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                .status(200)
                                .header("content-type", "image/png")
                                .body(MARK_IMAGE_BYTES, "image/png")))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getMarkImage")
    void whenMarkImageExists_thenReturnMarkImage() {
        mockRestClientBuilderFactory.getAuthTokenProvider().setAuthToken(token);

        final var markImage = inputRestApiAdapter.getMarkImage(APPLICATION_ID);

        assertThat(markImage.content()).isEqualTo(MARK_IMAGE_BYTES);
        assertThat(markImage.contentType()).isEqualTo("image/png");
    }
}
