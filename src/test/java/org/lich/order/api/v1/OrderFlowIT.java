package org.lich.order.api.v1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

/** Whole application against an in-JVM Kafka broker: REST call in, Kafka record out. */
@SpringBootTest(properties = "management.tracing.export.otlp.enabled=false")
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 3, topics = "order.notification",
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class OrderFlowIT {

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Value("${spring.embedded.kafka.brokers}")
    String brokers;

    @Test
    void createdOrderIsViewableAndPublished() throws Exception {
        String body = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c-9\",\"type\":\"ELECTRONICS\",\"amount\":99.50}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(body).get("id").asString();

        mvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("c-9"));

        var record = TopicReader.awaitByKey(brokers, "order.notification", id);
        assertThat(json.readTree(record.value()).get("type").asString()).isEqualTo("ELECTRONICS");
    }
}
