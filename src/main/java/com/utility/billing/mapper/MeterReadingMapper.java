package com.utility.billing.mapper;

import com.utility.billing.dto.response.MeterReadingResponse;
import com.utility.billing.entity.MeterReading;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for MeterReading entity and DTO conversions.
 */
@Mapper(componentModel = "spring")
public interface MeterReadingMapper {

    @Mapping(target = "meterId", source = "meter.id")
    @Mapping(target = "meterNumber", source = "meter.meterNumber")
    @Mapping(target = "capturedById", source = "capturedBy.id")
    @Mapping(target = "capturedByName", source = "capturedBy.fullName")
    MeterReadingResponse toResponse(MeterReading reading);
}
