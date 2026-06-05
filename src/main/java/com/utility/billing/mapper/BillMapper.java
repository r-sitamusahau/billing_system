package com.utility.billing.mapper;

import com.utility.billing.dto.response.BillResponse;
import com.utility.billing.entity.Bill;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Bill entity and DTO conversions.
 */
@Mapper(componentModel = "spring")
public interface BillMapper {

    @Mapping(target = "customerId", source = "customer.id")
    @Mapping(target = "customerName", source = "customer.fullName")
    @Mapping(target = "meterId", source = "meter.id")
    @Mapping(target = "meterNumber", source = "meter.meterNumber")
    @Mapping(target = "meterReadingId", source = "meterReading.id")
    @Mapping(target = "approvedById", source = "approvedBy.id")
    BillResponse toResponse(Bill bill);
}
