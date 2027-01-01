package org.lich.order.api.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.lich.order.api.v1.model.Order;
import org.lich.order.api.v1.util.OrderType;
import org.lich.order.api.v1.service.NotificationPublisher;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import tools.jackson.databind.json.JsonMapper;

class NotificationPublisherTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final JsonMapper json = JsonMapper.builder().build();
//    private String orderNotificationV1Topic;
    @Value("${app.topics.order-notification-v1}")
    public String orderNotificationV1Topic;
    private final NotificationPublisher publisher = new NotificationPublisher(kafka, json);
    private final Order order = new Order("o-1", "c-1", OrderType.GROCERY, BigDecimal.ONE, Instant.now());

    @Test
    @SuppressWarnings("unchecked")
    void sendsOrderAsJsonKeyedByOrderId() {
        SendResult<String, String> result = mock(SendResult.class, RETURNS_DEEP_STUBS);
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(result));

        publisher.publish(order);

        ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq("order.notification"), eq("o-1"), payload.capture());
        assertThat(json.readTree(payload.getValue()).get("type").asString()).isEqualTo("GROCERY");
    }

    @Test
    void asynchronousSendFailureDoesNotReachTheCaller() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        assertThatCode(() -> publisher.publish(order)).doesNotThrowAnyException();
    }
}
