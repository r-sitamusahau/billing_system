package com.utility.billing.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;


/**
 * Repository for invoking PostgreSQL stored procedures from the service layer.
 */
@Repository
public class BillProcedureRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public void markBillPaid(String billId) {
        entityManager.createNativeQuery("CALL mark_bill_paid(:billId)")
                .setParameter("billId", billId)
                .executeUpdate();
    }

    public void processOverdueBills() {
        entityManager.createNativeQuery("CALL process_overdue_bills()").executeUpdate();
    }
}
