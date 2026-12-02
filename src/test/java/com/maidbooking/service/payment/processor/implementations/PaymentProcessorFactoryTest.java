package com.maidbooking.service.payment.processor.implementations;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.enums.PaymentStatus;
import com.maidbooking.service.payment.processor.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.model.response.PaymentGatewayResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentProcessorFactoryTest {

    private final CardPaymentProcessor cardProcessor = new CardPaymentProcessor();
    private final UpiPaymentProcessor upiProcessor = new UpiPaymentProcessor();
    private final WalletPaymentProcessor walletProcessor = new WalletPaymentProcessor();

    @Test
    void givesTheProcessorForEachMethod() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(cardProcessor, upiProcessor, walletProcessor));

        assertThat(factory.processorFor(PaymentMethod.CARD)).isSameAs(cardProcessor);
        assertThat(factory.processorFor(PaymentMethod.UPI)).isSameAs(upiProcessor);
        assertThat(factory.processorFor(PaymentMethod.WALLET)).isSameAs(walletProcessor);
    }

    @Test
    void rejectsMethodWithoutProcessor() {
        PaymentProcessorFactory factory = new PaymentProcessorFactory(List.of(cardProcessor));

        assertThatThrownBy(() -> factory.processorFor(PaymentMethod.UPI))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("payment method UPI is not supported");
    }

    @Test
    void everyPaymentGetsItsOwnGatewayReference() {
        PaymentGatewayResponse first = upiProcessor.initiatePayment(new PaymentGatewayRequest(1L, BigDecimal.TEN));
        PaymentGatewayResponse second = upiProcessor.initiatePayment(new PaymentGatewayRequest(2L, BigDecimal.TEN));

        assertThat(first.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(first.getGatewayReference()).startsWith("UPI-");
        assertThat(second.getGatewayReference()).isNotEqualTo(first.getGatewayReference());
    }

    @Test
    void chargingTheSamePaymentTwiceReturnsTheSameCharge() {
        PaymentGatewayResponse first = upiProcessor.initiatePayment(new PaymentGatewayRequest(1L, BigDecimal.TEN));
        PaymentGatewayResponse retry = upiProcessor.initiatePayment(new PaymentGatewayRequest(1L, BigDecimal.TEN));

        assertThat(retry).isEqualTo(first);
    }
}
