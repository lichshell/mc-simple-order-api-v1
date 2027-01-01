package org.lich.order.api.v1.service;

import org.lich.order.api.v1.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class NotificationPublisher {

    public static final String TOPIC = "order.notification";

//    public String orderNotificationV1Topic;
    private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;

    public NotificationPublisher(KafkaTemplate<String, String> kafka,
                                 JsonMapper json) {
        this.kafka = kafka;
        this.json = json;
//        this.orderNotificationV1Topic = topic;
    }

    public void publish(Order order) {
        kafka.send(TOPIC, order.id(), json.writeValueAsString(order))
                .whenComplete((result, error) -> {
                    if (error != null) {
                        log.error("Notification NOT published orderId={}", order.id(), error);
                    } else {
                        log.info("Notification published orderId={} partition={} offset={}", order.id(),
                                result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                    }
                });
    }
}
