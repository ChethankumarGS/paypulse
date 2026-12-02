package com.paypulse.events;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paypulse.domain.AuthorizationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Publishes each decision to Kafka. The message key is the merchant id, so all events for one merchant
 * land on the same partition and keep their order.
 */
@Component
public class KafkaEventPublisher implements EventPublisher {

    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;
    private final String topic;

    public KafkaEventPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper,
                               @Value("${paypulse.topic}") String topic) {
        this.kafka = kafka;
        this.mapper = mapper;
        this.topic = topic;
    }

    @Override
    public void publish(AuthorizationResult result) {
        try {
            kafka.send(topic, result.merchantId(), mapper.writeValueAsString(result));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("could not serialise decision event", e);
        }
    }
}
