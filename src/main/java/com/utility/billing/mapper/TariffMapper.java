package com.utility.billing.mapper;

import com.utility.billing.dto.request.TariffRequest;
import com.utility.billing.dto.response.TariffResponse;
import com.utility.billing.dto.response.TariffTierResponse;
import com.utility.billing.entity.Tariff;
import com.utility.billing.entity.TariffTier;
import org.mapstruct.*;

/**
 * MapStruct mapper for Tariff and TariffTier entity conversions.
 */
@Mapper(componentModel = "spring")
public interface TariffMapper {

    TariffResponse toResponse(Tariff tariff);

    TariffTierResponse toTierResponse(TariffTier tier);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "tiers", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Tariff toEntity(TariffRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "tiers", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void updateEntity(TariffRequest request, @MappingTarget Tariff tariff);
}
