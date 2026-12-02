package com.paypulse.web;

import com.paypulse.audit.AuditSink;
import com.paypulse.audit.CassandraAuditSink;
import com.paypulse.audit.LogAuditSink;
import com.paypulse.service.AuthorizationEngine;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;

@Configuration
public class AppConfig {

    @Bean
    public AuthorizationEngine engine(
            @Value("${paypulse.limit.hard}") BigDecimal hard,
            @Value("${paypulse.limit.review}") BigDecimal review,
            @Value("${paypulse.velocity.max}") int velocityMax,
            @Value("${paypulse.velocity.window-seconds}") long windowSeconds) {
        return new AuthorizationEngine(Clock.systemUTC(), hard, review, velocityMax, Duration.ofSeconds(windowSeconds));
    }

    @Bean
    public NewTopic decisionsTopic(@Value("${paypulse.topic}") String topic,
                                   @Value("${paypulse.partitions}") int partitions) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(1).build();
    }

    @Bean
    @ConditionalOnProperty(name = "paypulse.audit", havingValue = "log", matchIfMissing = true)
    public AuditSink logAuditSink() {
        return new LogAuditSink();
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "paypulse.audit", havingValue = "cassandra")
    public CassandraAuditSink cassandraAuditSink(
            @Value("${paypulse.cassandra.host}") String host,
            @Value("${paypulse.cassandra.port}") int port,
            @Value("${paypulse.cassandra.datacenter}") String dc) {
        return new CassandraAuditSink(host, port, dc);
    }
}
