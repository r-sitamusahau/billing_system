package com.utility.billing.mapper;

import com.utility.billing.dto.response.PrepaidBalanceResponse;
import com.utility.billing.dto.response.PrepaidTransactionResponse;
import com.utility.billing.entity.Meter;
import com.utility.billing.entity.PrepaidTransaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for prepaid balance and transaction DTOs.
 */
@Mapper(componentModel = "spring")
public interface PrepaidMapper {

    @Mapping(target = "meterId", source = "id")
    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", source = "customer.fullName")
    PrepaidBalanceResponse toBalanceResponse(Meter meter);

    @Mapping(target = "meterId", source = "meter.id")
    @Mapping(target = "meterNumber", source = "meter.meterNumber")
    @Mapping(target = "customerId", source = "customer.id")
    PrepaidTransactionResponse toTransactionResponse(PrepaidTransaction transaction);
}
