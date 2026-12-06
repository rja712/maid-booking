package com.maidbooking.event;

import com.maidbooking.event.factory.EventHandler;
import com.maidbooking.event.factory.EventHandlerFactory;
import com.maidbooking.model.event.RefundRequestedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SpringEventSubscriberTest {

    private final RefundRequestedEvent event = new RefundRequestedEvent(70L);
    private final SpringEventEnvelope envelope = new SpringEventEnvelope(event);

    @Mock
    private EventHandlerFactory eventHandlerFactory;

    @Mock
    private EventHandler<Object> eventHandler;

    @InjectMocks
    private SpringEventSubscriber springEventSubscriber;

    @BeforeEach
    void setUp() {
        when(eventHandlerFactory.eventHandlerFor("RefundRequestedEvent")).thenReturn(eventHandler);
    }

    @Test
    void handsTheWrappedEventToItsHandler() {
        springEventSubscriber.onEvent(envelope);

        verify(eventHandler).handle(event);
    }

    @Test
    void aFailingHandlerIsLoggedNotThrown() {
        doThrow(new IllegalStateException("booking plan 3 has no successful payment to refund")).when(eventHandler).handle(event);

        assertThatCode(() -> springEventSubscriber.onEvent(envelope)).doesNotThrowAnyException();
    }
}
