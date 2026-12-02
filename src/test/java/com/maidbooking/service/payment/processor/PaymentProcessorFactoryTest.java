package com.maidbooking.service.payment.processor;

import com.maidbooking.exception.InvalidRequestException;
import com.maidbooking.mock.MockPaymentGateway;
import com.maidbooking.model.enums.PaymentMethod;
import com.maidbooking.model.request.PaymentGatewayRequest;
import com.maidbooking.service.payment.processor.*;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;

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
    void processorPassesTheRequestToTheGateway() {
        PaymentGatewayRequest request = new PaymentGatewayRequest(1L, BigDecimal.TEN);

        try (MockedStatic<MockPaymentGateway> mockPaymentGateway = mockStatic(MockPaymentGateway.class)) {

            cardProcessor.initiatePayment(request);

            mockPaymentGateway.verify(() -> MockPaymentGateway.initiatePayment(request));
        }
    }
}
