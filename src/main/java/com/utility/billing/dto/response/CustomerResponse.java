package com.utility.billing.dto.response;

import com.utility.billing.enums.CustomerStatus;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Response DTO for customer profile information.
 */
@Data
public class CustomerResponse {

    private String id;
    private String fullName;
    private String nationalId;
    private String email;
    private String countryCode;
    private String phoneNumber;
    private String fullPhone;
    private String address;
    private CustomerStatus status;
    private String linkedUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
