package ch.admin.bazg.prezius.application.adapter.out.rest.input;

import ch.admin.bit.jeap.security.restclient.JeapOAuth2RestClientBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
class InputRestClientConfig {

    private final InputRestProperties inputRestProperties;
    private final JeapOAuth2RestClientBuilderFactory restClientBuilderFactory;

    @Bean
    @Profile("!mock-restclient")
    RestClient preziusInputRestClient() {
        final var requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        return restClientBuilderFactory
                .createForClientRegistryId(inputRestProperties.clientId())
                .requestFactory(requestFactory)
                .baseUrl(inputRestProperties.apiUrl())
                .build();
    }
}
