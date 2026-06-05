package com.utility.billing.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for meter reading records.
 */
@Data
public class MeterReadingResponse {

    private String id;
    private String meterId;
    private String meterNumber;
    private BigDecimal previousReading;
    private BigDecimal currentReading;
    private BigDecimal consumption;
    private LocalDate readingDate;
    private Integer readingMonth;
    private Integer readingYear;
    private String capturedById;
    private String capturedByName;
    private LocalDateTime createdAt;
}
