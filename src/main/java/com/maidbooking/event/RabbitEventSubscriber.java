package com.maidbooking.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.event.factory.EventHandler;
import com.maidbooking.event.factory.EventHandlerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "booking.event.type", havingValue = "rabbit")
public class RabbitEventSubscriber {

    private final EventHandlerFactory eventHandlerFactory;
    private final ObjectMapper objectMapper;

    @RabbitListener(queuesToDeclare = @Queue("${booking.event.rabbit.queue}"))
    public void onEvent(Message message) {

        String eventTypeName = message.getMessageProperties().getType();
        EventHandler<Object> eventHandler = eventHandlerFactory.eventHandlerFor(eventTypeName);
        Object event = fromJson(message.getBody(), eventHandler.getEventType());

        eventHandler.handle(event);
    }

    private Object fromJson(byte[] body, Class<Object> eventType) {
        try {
            return objectMapper.readValue(body, eventType);
        } catch (IOException exception) {
            throw new AmqpRejectAndDontRequeueException("Event not readable. eventType=" + eventType.getSimpleName(), exception);
        }
    }
}
