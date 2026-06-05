package com.utility.billing.dto.request;

import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.enums.MeterType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Data;

import java.time.LocalDate;

/**
 * Request DTO for creating or updating utility meters.
 */
@Data
public class MeterRequest {

    @NotBlank(message = "Meter number must not be blank")
    private String meterNumber;

    @NotNull(message = "Meter type must not be null")
    private MeterType meterType;

    @NotNull(message = "Installation date must not be null")
    @PastOrPresent(message = "Installation date cannot be in the future")
    private LocalDate installationDate;

    @NotNull(message = "Status must not be null")
    private MeterStatus status;

    @NotNull(message = "Billing model must not be null")
    private BillingModel billingModel = BillingModel.POSTPAID;

    @NotNull(message = "Customer ID must not be null")
    private String customerId;
}
