package com.maidbooking.event;

import com.maidbooking.event.factory.EventHandlerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SpringEventSubscriber {

    private final EventHandlerFactory eventHandlerFactory;

    @Async
    @EventListener
    public void onEvent(SpringEventEnvelope envelope) {

        Object event = envelope.event();
        String eventTypeName = event.getClass().getSimpleName();

        try {
            eventHandlerFactory.eventHandlerFor(eventTypeName).handle(event);
        } catch (RuntimeException exception) {
            log.warn("Event handling failed. eventType={} event={}", eventTypeName, event, exception);
        }
    }
}
