package ch.admin.bazg.prezius.application.common.mocks;

import ch.admin.bazg.prezius.application.PreziusApplicationApplication;
import ch.admin.bazg.prezius.application.application.ports.out.message.PublishTransactionalEventsPort;
import ch.admin.bazg.prezius.application.application.ports.out.message.SendNotificationPort;
import ch.admin.bazg.prezius.register.publicapi.client.ApiClient;
import ch.admin.bit.jeap.messaging.mockkafka.KafkaMockTestConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.messaging.OutboxMessagingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.OutboxConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import ch.admin.bit.jeap.messaging.transactionaloutbox.scheduling.OutboxSchedulingConfig;
import ch.admin.bit.jeap.messaging.transactionaloutbox.transaction.OutboxTransactionConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.NetworkClient;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.RestClient;

@Configuration
@EnableAutoConfiguration(exclude = {
        OutboxSchedulingConfig.class,
        OutboxTransactionConfig.class,
        OutboxMessagingConfig.class,
        OutboxConfig.class
})
@Import({KafkaMockTestConfig.class, PreziusApplicationApplication.class})
public class ITMockConfiguration {

    @Bean
    @Primary
    @Profile(MockProfiles.MOCK_MESSAGESENDER)
    public PublishTransactionalEventsPort publishTransactionalEventsPort() {
        return Mockito.mock();
    }

    @Bean
    @Primary
    @Profile(MockProfiles.MOCK_MESSAGESENDER)
    public TransactionalOutbox transactionalOutbox() {
        return Mockito.mock();
    }

    @Bean
    @Primary
    @Profile(MockProfiles.MOCK_MESSAGESENDER)
    public SendNotificationPort sendNotificationPort() {
        return Mockito.mock();
    }

    @Bean
    @Primary
    @Profile(MockProfiles.MOCK_REST_CLIENT)
    ApiClient registerApiClient() {
        return Mockito.mock(ApiClient.class);
    }

    @Bean
    @Profile(MockProfiles.MOCK_REST_CLIENT)
    RestClient preziusInputRestClient() {
        return Mockito.mock(RestClient.class);
    }

}
