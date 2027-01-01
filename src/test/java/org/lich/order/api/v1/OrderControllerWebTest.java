package org.lich.order.api.v1;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.lich.order.api.v1.controller.OrderController;
import org.lich.order.api.v1.service.NotificationPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** HTTP contract only: status codes, JSON binding and validation. */
@WebMvcTest(OrderController.class)
@Import(OrderControllerWebTest.Metrics.class)
class OrderControllerWebTest {

    @TestConfiguration
    static class Metrics {
        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Autowired
    MockMvc mvc;

    @MockitoBean
    NotificationPublisher publisher;

    @Test
    void validOrderReturns201() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c-1\",\"type\":\"BOOKS\",\"amount\":25}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.type").value("BOOKS"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"customerId\":\"\",\"type\":\"BOOKS\",\"amount\":25}",
            "{\"customerId\":\"c-1\",\"amount\":25}",
            "{\"customerId\":\"c-1\",\"type\":\"TOYS\",\"amount\":25}",
            "{\"customerId\":\"c-1\",\"type\":\"BOOKS\",\"amount\":-1}"
    })
    void invalidOrderReturns400AndPublishesNothing(String body) throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verify(publisher, never()).publish(any());
    }
}
