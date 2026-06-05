package com.utility.billing.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;


/**
 * Request DTO for generating a bill from a meter reading.
 */
@Data
public class BillGenerateRequest {

    @NotNull(message = "Meter reading ID must not be null")
    private String meterReadingId;
}
