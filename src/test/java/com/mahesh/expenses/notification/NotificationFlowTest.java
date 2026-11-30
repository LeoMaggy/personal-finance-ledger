package com.mahesh.expenses.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.mahesh.expenses.events.KafkaTestSupport;
import com.mahesh.expenses.events.KafkaTopics;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {"app.kafka.enabled=true", "app.kafka.retry-interval-ms=100", "app.kafka.retry-attempts=2"})
@EmbeddedKafka(bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class NotificationFlowTest {

    @Autowired NotificationSender sender;          // the Kafka one, because app.kafka.enabled=true
    @Autowired EmbeddedKafkaBroker broker;
    @MockitoBean SmtpMailer mailer;                // no real emails; counts what would have been sent

    @Test
    void theKafkaSenderIsTheOneInUse() {
        assertThat(sender).isInstanceOf(KafkaNotificationSender.class);
    }

    @Test
    void aRedeliveredMessageIsEmailedOnlyOnce() {
        var first = NotificationMessage.of("dup@example.com", "Hello", "Body");
        var marker = NotificationMessage.of("dup@example.com", "Marker", "Body");

        sender.send(first);
        sender.send(first);                        // the same id again, as a redelivery would bring it
        sender.send(marker);                       // same key, same partition: processed after both copies

        verify(mailer, timeout(20_000)).send(argThat(hasId(marker)));
        verify(mailer, times(1)).send(argThat(hasId(first)));
    }

    @Test
    void aMessageThatKeepsFailingIsRetriedThenDeadLettered() {
        var bad = NotificationMessage.of("broken@example.com", "Will fail", "Body");
        doThrow(new MailSendException("SMTP server down")).when(mailer).send(argThat(hasId(bad)));

        sender.send(bad);

        var dlt = KafkaTestSupport.readUntil(broker, KafkaTopics.NOTIFICATIONS + KafkaTopics.DLT_SUFFIX,
                r -> r.value().contains(bad.id().toString()), Duration.ofSeconds(20));
        assertThat(dlt).filteredOn(r -> r.value().contains(bad.id().toString()))
                .singleElement()
                .satisfies(r -> assertThat(r.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE)).isNotNull());
        verify(mailer, times(3)).send(argThat(hasId(bad)));      // 1 attempt + 2 retries
    }

    private static ArgumentMatcher<NotificationMessage> hasId(NotificationMessage expected) {
        return m -> m != null && m.id().equals(expected.id());
    }
}