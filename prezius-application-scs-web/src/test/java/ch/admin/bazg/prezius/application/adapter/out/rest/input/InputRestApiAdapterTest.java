package ch.admin.bazg.prezius.application.adapter.out.rest.input;

import ch.admin.bazg.prezius.application.domain.exception.MarkImageNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class InputRestApiAdapterTest {

    private static final String BASE_URL = "http://localhost:8086/prezius-input";
    private static final UUID APPLICATION_ID = UUID.fromString("a3b5c7d9-e1f2-4a5b-8c9d-0e1f2a3b4c5d");
    private static final String MARK_IMAGE_URL = BASE_URL + "/public-api/documents/" + APPLICATION_ID + "/MARK_IMAGE/files/last";

    @Test
    void whenMarkImageExists_thenReturnContentAndContentType() {
        final var restClientBuilder = RestClient.builder().baseUrl(BASE_URL);
        final var mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        final var imageBytes = new byte[]{1, 2, 3, 4, 5};
        mockServer.expect(requestTo(MARK_IMAGE_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(imageBytes, MediaType.IMAGE_PNG));

        final var markImage = new InputRestApiAdapter(restClientBuilder.build()).getMarkImage(APPLICATION_ID);

        assertThat(markImage.content()).isEqualTo(imageBytes);
        assertThat(markImage.contentType()).isEqualTo("image/png");
        mockServer.verify();
    }

    @Test
    void whenResponseHasNoContentType_thenFallBackToOctetStream() {
        final var restClientBuilder = RestClient.builder().baseUrl(BASE_URL);
        final var mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        final var imageBytes = new byte[]{10, 20, 30};
        mockServer.expect(requestTo(MARK_IMAGE_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(imageBytes, (MediaType) null));

        final var markImage = new InputRestApiAdapter(restClientBuilder.build()).getMarkImage(APPLICATION_ID);

        assertThat(markImage.contentType()).isEqualTo(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        mockServer.verify();
    }

    @Test
    void whenInputReturnsNotFound_thenThrowMarkImageNotFoundException() {
        final var restClientBuilder = RestClient.builder().baseUrl(BASE_URL);
        final var mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        mockServer.expect(requestTo(MARK_IMAGE_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withResourceNotFound());

        final var adapter = new InputRestApiAdapter(restClientBuilder.build());

        assertThatThrownBy(() -> adapter.getMarkImage(APPLICATION_ID))
                .isInstanceOf(MarkImageNotFoundException.class);
        mockServer.verify();
    }
}
