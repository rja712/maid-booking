package com.maidbooking.event;

import com.maidbooking.event.factory.EventPubSubType;
import com.maidbooking.event.factory.EventPublisherFactory;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class EventPublisherFactoryTest {

    private final SpringEventPublisher springEventPublisher = new SpringEventPublisher(mock(ApplicationEventPublisher.class));

    @Test
    void givesThePublisherOfTheConfiguredType() {
        assertThat(factoryOf(EventPubSubType.SPRING).eventPublisher()).isSameAs(springEventPublisher);
    }

    @Test
    void failsWhenNoPublisherMatchesTheConfiguredType() {
        EventPublisherFactory factory = new EventPublisherFactory(List.of());
        ReflectionTestUtils.setField(factory, "eventPubSubType", EventPubSubType.SPRING);

        assertThatThrownBy(factory::eventPublisher)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("no event publisher found for type SPRING");
    }

    private EventPublisherFactory factoryOf(EventPubSubType eventPubSubType) {
        EventPublisherFactory factory = new EventPublisherFactory(List.of(springEventPublisher));
        ReflectionTestUtils.setField(factory, "eventPubSubType", eventPubSubType);
        return factory;
    }
}
