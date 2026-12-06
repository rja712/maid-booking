package com.maidbooking.event;

import com.maidbooking.model.event.RefundRequestedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SpringEventPublisherTest {

    @Mock
    private ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    private SpringEventPublisher springEventPublisher;

    @Test
    void handsTheEventToSpringInsideAnEnvelope() {
        RefundRequestedEvent event = new RefundRequestedEvent(70L);

        springEventPublisher.publish(event);

        verify(applicationEventPublisher).publishEvent(new SpringEventEnvelope(event));
    }
}
