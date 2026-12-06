package com.maidbooking.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.maidbooking.event.factory.EventHandlerFactory;
import com.maidbooking.service.payment.RefundPaymentService;
import com.maidbooking.service.refund.RefundRequestedHandler;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitEventSubscriberTest {

    private final RefundPaymentService refundPaymentService = mock(RefundPaymentService.class);
    private final EventHandlerFactory eventHandlerFactory = new EventHandlerFactory(List.of(new RefundRequestedHandler(refundPaymentService)));
    private final RabbitEventSubscriber rabbitEventSubscriber = new RabbitEventSubscriber(eventHandlerFactory, new ObjectMapper());

    @Test
    void readsTheJsonAndHandsTheEventToItsHandler() {
        rabbitEventSubscriber.onEvent(message("RefundRequestedEvent", "{\"refundId\":70}"));

        verify(refundPaymentService).processRefund(70L);
    }

    @Test
    void unreadableMessageIsRejectedWithoutRequeue() {
        assertThatThrownBy(() -> rabbitEventSubscriber.onEvent(message("RefundRequestedEvent", "not json")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }

    @Test
    void unknownEventTypeFails() {
        assertThatThrownBy(() -> rabbitEventSubscriber.onEvent(message("UnknownEvent", "{}")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no event handler found for type UnknownEvent");
    }

    private Message message(String eventTypeName, String body) {
        MessageProperties messageProperties = new MessageProperties();
        messageProperties.setType(eventTypeName);
        return new Message(body.getBytes(StandardCharsets.UTF_8), messageProperties);
    }
}
