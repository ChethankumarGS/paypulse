package com.paypulse.events;

import com.paypulse.domain.AuthorizationResult;

public interface EventPublisher {
    void publish(AuthorizationResult result);
}
