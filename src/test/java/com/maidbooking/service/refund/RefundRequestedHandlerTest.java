package com.maidbooking.service.refund;

import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.service.payment.RefundPaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RefundRequestedHandlerTest {

    @Mock
    private RefundPaymentService refundPaymentService;

    @InjectMocks
    private RefundRequestedHandler refundRequestedHandler;

    @Test
    void handlesRefundRequestedEvents() {
        assertThat(refundRequestedHandler.getEventType()).isEqualTo(RefundRequestedEvent.class);
    }

    @Test
    void processesTheRefundInTheEvent() {
        refundRequestedHandler.handle(new RefundRequestedEvent(70L));

        verify(refundPaymentService).processRefund(70L);
    }
}
