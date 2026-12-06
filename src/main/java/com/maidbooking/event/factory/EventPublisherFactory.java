package com.maidbooking.event.factory;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class EventPublisherFactory {

    private final List<EventPublisher> publishers;

    @Value("${booking.event.type}")
    private EventPubSubType eventPubSubType;

    public EventPublisher eventPublisher() {
        return publishers.stream()
                .filter(publisher -> publisher.getEventPubSubType() == eventPubSubType)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no event publisher found for type " + eventPubSubType));
    }
}
