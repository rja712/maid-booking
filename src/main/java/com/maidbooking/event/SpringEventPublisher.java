package com.maidbooking.event;

import com.maidbooking.event.factory.EventPubSubType;
import com.maidbooking.event.factory.EventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SpringEventPublisher implements EventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    @Override
    public EventPubSubType getEventPubSubType() {
        return EventPubSubType.SPRING;
    }

    @Override
    public void publish(Object event) {
        applicationEventPublisher.publishEvent(new SpringEventEnvelope(event));
    }
}
