package com.maidbooking.event;

import com.maidbooking.event.factory.EventHandlerFactory;
import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.service.payment.RefundPaymentService;
import com.maidbooking.service.refund.RefundRequestedHandler;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class EventHandlerFactoryTest {

    private final RefundRequestedHandler refundRequestedHandler = new RefundRequestedHandler(mock(RefundPaymentService.class));
    private final EventHandlerFactory eventHandlerFactory = new EventHandlerFactory(List.of(refundRequestedHandler));

    @Test
    void givesTheHandlerForTheEventTypeName() {
        assertThat(eventHandlerFactory.eventHandlerFor(RefundRequestedEvent.class.getSimpleName())).isSameAs(refundRequestedHandler);
    }

    @Test
    void failsWhenNoHandlerMatchesTheEventTypeName() {
        assertThatThrownBy(() -> eventHandlerFactory.eventHandlerFor("UnknownEvent"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no event handler found for type UnknownEvent");
    }
}
