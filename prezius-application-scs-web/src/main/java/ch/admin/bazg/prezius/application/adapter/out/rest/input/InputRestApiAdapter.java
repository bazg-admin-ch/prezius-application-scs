package ch.admin.bazg.prezius.application.adapter.out.rest.input;

import ch.admin.bazg.prezius.application.application.ports.out.external.GetMarkImagePort;
import ch.admin.bazg.prezius.application.domain.exception.MarkImageNotFoundException;
import ch.admin.bazg.prezius.application.domain.valueobject.MarkImage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Objects;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
class InputRestApiAdapter implements GetMarkImagePort {

    private static final String MARK_IMAGE_DOCUMENT_GROUP = "MARK_IMAGE";

    @Qualifier("preziusInputRestClient")
    private final RestClient restClient;

    @Override
    @Retryable(exclude = MarkImageNotFoundException.class)
    public MarkImage getMarkImage(final UUID applicationId) {
        log.info("Downloading mark image from prezius-input for application {}", applicationId);
        final ResponseEntity<byte[]> response;
        try {
            response = restClient
                    .get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/public-api/documents/{applicationId}/{documentGroup}/files/last")
                            .build(applicationId, MARK_IMAGE_DOCUMENT_GROUP))
                    .retrieve()
                    .toEntity(byte[].class);
        } catch (final HttpClientErrorException.NotFound exception) {
            throw new MarkImageNotFoundException(applicationId);
        }

        final var contentType = Objects.requireNonNullElse(
                response.getHeaders().getContentType(), MediaType.APPLICATION_OCTET_STREAM).toString();
        final byte[] body = Objects.requireNonNull(response.getBody(), "Mark image response body is null");

        log.info("Successfully downloaded mark image for application {}", applicationId);
        return new MarkImage(body, contentType);
    }
}
