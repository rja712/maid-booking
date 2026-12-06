package com.maidbooking.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.model.event.RefundRequestedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitEventPublisherTest {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final RabbitEventPublisher rabbitEventPublisher = new RabbitEventPublisher(rabbitTemplate, new ObjectMapper());

    @Test
    void sendsTheEventAsJsonToTheQueueWithItsTypeName() {
        ReflectionTestUtils.setField(rabbitEventPublisher, "queue", "maid-booking.events");

        rabbitEventPublisher.publish(new RefundRequestedEvent(70L));

        ArgumentCaptor<Message> sentMessage = ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq("maid-booking.events"), sentMessage.capture());
        assertThat(sentMessage.getValue().getMessageProperties().getType()).isEqualTo("RefundRequestedEvent");
        assertThat(new String(sentMessage.getValue().getBody(), StandardCharsets.UTF_8)).isEqualTo("{\"refundId\":70}");
    }
}
