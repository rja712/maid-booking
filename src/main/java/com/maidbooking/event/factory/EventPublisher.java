package com.maidbooking.event.factory;

public interface EventPublisher {

    EventPubSubType getEventPubSubType();

    void publish(Object event);
}
