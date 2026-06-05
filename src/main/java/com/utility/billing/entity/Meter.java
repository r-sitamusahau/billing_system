package com.utility.billing.entity;

import com.utility.billing.enums.BillingModel;
import com.utility.billing.enums.MeterStatus;
import com.utility.billing.enums.MeterType;

import java.math.BigDecimal;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

/**
 * Utility meter installed at a customer premises.
 */
@Entity
@Table(name = "meters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Meter extends BaseEntity {

    @Id
    @Column(length = 10)
    private String id;

    @Column(name = "meter_number", nullable = false, unique = true)
    private String meterNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "meter_type", nullable = false)
    private MeterType meterType;

    @Column(name = "installation_date", nullable = false)
    private LocalDate installationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MeterStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_model", nullable = false)
    private BillingModel billingModel;

    @Column(name = "prepaid_balance", nullable = false, precision = 15, scale = 2)
    private BigDecimal prepaidBalance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;
}
