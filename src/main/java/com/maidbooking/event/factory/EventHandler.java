package com.maidbooking.event.factory;

public interface EventHandler<T> {

    Class<T> getEventType();

    void handle(T event);
}
