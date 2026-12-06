package com.maidbooking.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.event.factory.EventPubSubType;
import com.maidbooking.event.factory.EventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "booking.event.type", havingValue = "rabbit")
public class RabbitEventPublisher implements EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Value("${booking.event.rabbit.queue}")
    private String queue;

    @Override
    public EventPubSubType getEventPubSubType() {
        return EventPubSubType.RABBIT;
    }

    @Override
    public void publish(Object event) {

        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setType(event.getClass().getSimpleName());
        messageProperties.setContentType(MessageProperties.CONTENT_TYPE_JSON);

        rabbitTemplate.send(queue, new Message(toJson(event), messageProperties));
    }

    private byte[] toJson(Object event) {
        try {
            return objectMapper.writeValueAsString(event).getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Event not serializable: " + event, exception);
        }
    }
}
