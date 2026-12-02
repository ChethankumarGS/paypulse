package com.paypulse.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paypulse.domain.AuthorizationResult;
import com.paypulse.service.MerchantAnalytics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AnalyticsConsumer {

    private final ObjectMapper mapper;
    private final MerchantAnalytics analytics;

    public AnalyticsConsumer(ObjectMapper mapper, MerchantAnalytics analytics) {
        this.mapper = mapper;
        this.analytics = analytics;
    }

    @KafkaListener(topics = "${paypulse.topic}", groupId = "paypulse-analytics")
    public void onMessage(String payload) throws Exception {
        analytics.record(mapper.readValue(payload, AuthorizationResult.class));
    }
}
