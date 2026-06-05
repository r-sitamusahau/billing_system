package com.utility.billing.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

/**
 * Generates simple memorable IDs in format 000, 001, 002 using PostgreSQL sequences.
 */
@Component
public class SimpleIdGenerator {

    @PersistenceContext
    private EntityManager entityManager;

    public String nextUserId() {
        return nextId("user_id_seq");
    }

    public String nextCustomerId() {
        return nextId("customer_id_seq");
    }

    public String nextMeterId() {
        return nextId("meter_id_seq");
    }

    public String nextReadingId() {
        return nextId("reading_id_seq");
    }

    public String nextTariffId() {
        return nextId("tariff_id_seq");
    }

    public String nextTierId() {
        return nextId("tier_id_seq");
    }

    public String nextBillId() {
        return nextId("bill_id_seq");
    }

    public String nextPaymentId() {
        return nextId("payment_id_seq");
    }

    public String nextNotificationId() {
        return nextId("notification_id_seq");
    }

    public String nextPrepaidTxId() {
        return nextId("prepaid_tx_id_seq");
    }

    private String nextId(String sequenceName) {
        Number value = (Number) entityManager
                .createNativeQuery("SELECT nextval('" + sequenceName + "')")
                .getSingleResult();
        return String.format("%03d", value.longValue());
    }
}
