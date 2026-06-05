package com.utility.billing.mapper;

import com.utility.billing.dto.response.NotificationResponse;
import com.utility.billing.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * MapStruct mapper for Notification entity and DTO conversions.
 */
@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "customerId", source = "customer.id")
    NotificationResponse toResponse(Notification notification);
}
