package com.maidbooking.service.refund;

import com.maidbooking.event.factory.EventHandler;
import com.maidbooking.model.event.RefundRequestedEvent;
import com.maidbooking.service.payment.RefundPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RefundRequestedHandler implements EventHandler<RefundRequestedEvent> {

    private final RefundPaymentService refundPaymentService;

    @Override
    public Class<RefundRequestedEvent> getEventType() {
        return RefundRequestedEvent.class;
    }

    @Override
    public void handle(RefundRequestedEvent event) {
        refundPaymentService.processRefund(event.refundId());
    }
}
