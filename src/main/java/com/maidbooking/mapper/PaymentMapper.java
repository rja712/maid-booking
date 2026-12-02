package com.maidbooking.mapper;

import com.maidbooking.model.entity.Payment;
import com.maidbooking.model.response.MakePaymentResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    MakePaymentResponse toMakePaymentResponse(Payment payment);
}
