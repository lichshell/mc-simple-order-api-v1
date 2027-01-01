package org.lich.order.api.v1;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class OrderApiApplication {
    @Value("${app.topics.order-notification-v1}")
    public String orderNotificationV1Topic;

    public static void main(String[] args) {
        SpringApplication.run(OrderApiApplication.class, args);
    }

    @Bean
    NewTopic notificationTopic() {
        // retention.ms=-1: notifications are kept, not expired
        return TopicBuilder.name(orderNotificationV1Topic).partitions(3).replicas(1)
                .config("retention.ms", "-1").build();
    }
}
