package com.utility.billing.mapper;

import com.utility.billing.dto.response.PaymentResponse;
import com.utility.billing.entity.Payment;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Payment entity and DTO conversions.
 */
@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "billId", source = "bill.id")
    @Mapping(target = "billNumber", source = "bill.billNumber")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", source = "customer.fullName")
    @Mapping(target = "processedById", source = "processedBy.id")
    PaymentResponse toResponse(Payment payment);
}
