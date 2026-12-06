package com.maidbooking.event.factory;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class EventHandlerFactory {

    private final List<EventHandler<?>> handlers;

    @SuppressWarnings("unchecked")
    public EventHandler<Object> eventHandlerFor(String eventTypeName) {
        return (EventHandler<Object>) handlers.stream()
                .filter(handler -> handler.getEventType().getSimpleName().equals(eventTypeName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no event handler found for type " + eventTypeName));
    }
}
