-- Database routines: triggers, stored procedures, and cursor-based overdue processing

-- Sequence for bill numbers
CREATE SEQUENCE IF NOT EXISTS bill_number_seq START 1000;

-- Sequence for payment references
CREATE SEQUENCE IF NOT EXISTS payment_reference_seq START 5000;

-- Trigger: on bill insert, create BILL_GENERATED notification
CREATE OR REPLACE FUNCTION fn_bill_generated_notification()
RETURNS TRIGGER AS $$
DECLARE
    v_customer_name VARCHAR(255);
    v_message TEXT;
BEGIN
    SELECT full_name INTO v_customer_name FROM customers WHERE id = NEW.customer_id;

    v_message := 'Dear ' || v_customer_name || ', Your ' ||
                 TO_CHAR(TO_DATE(NEW.billing_month::TEXT || '/' || NEW.billing_year::TEXT, 'MM/YYYY'), 'Month YYYY') ||
                 ' utility bill of ' || NEW.total_amount || ' FRW has been successfully processed.';

    INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
    VALUES (uuid_generate_v4(), NEW.customer_id, v_message, 'BILL_GENERATED', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_bill_generated_notification
    AFTER INSERT ON bills
    FOR EACH ROW
    EXECUTE FUNCTION fn_bill_generated_notification();

-- Stored Procedure: mark bill as PAID and insert payment notification
CREATE OR REPLACE PROCEDURE mark_bill_paid(p_bill_id UUID)
LANGUAGE plpgsql
AS $$
DECLARE
    v_customer_id UUID;
    v_customer_name VARCHAR(255);
    v_bill_number VARCHAR(50);
    v_total_amount DECIMAL(15,2);
    v_message TEXT;
BEGIN
    SELECT customer_id, bill_number, total_amount
    INTO v_customer_id, v_bill_number, v_total_amount
    FROM bills WHERE id = p_bill_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Bill not found: %', p_bill_id;
    END IF;

    UPDATE bills
    SET status = 'PAID',
        outstanding_balance = 0,
        amount_paid = total_amount,
        updated_at = CURRENT_TIMESTAMP
    WHERE id = p_bill_id;

    SELECT full_name INTO v_customer_name FROM customers WHERE id = v_customer_id;

    v_message := 'Dear ' || v_customer_name || ', Your payment for bill ' || v_bill_number ||
                 ' of ' || v_total_amount || ' FRW has been received. Outstanding balance: 0 FRW.';

    INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
    VALUES (uuid_generate_v4(), v_customer_id, v_message, 'PAYMENT_RECEIVED', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
END;
$$;

-- Stored Procedure with CURSOR: process overdue bills
CREATE OR REPLACE PROCEDURE process_overdue_bills()
LANGUAGE plpgsql
AS $$
DECLARE
    overdue_cursor CURSOR FOR
        SELECT b.id, b.customer_id, b.bill_number, b.total_amount, b.outstanding_balance,
               c.full_name AS customer_name
        FROM bills b
        JOIN customers c ON c.id = b.customer_id
        WHERE b.status IN ('APPROVED', 'PENDING')
          AND b.due_date < CURRENT_DATE
          AND b.outstanding_balance > 0;

    rec RECORD;
    v_message TEXT;
BEGIN
    OPEN overdue_cursor;
    LOOP
        FETCH overdue_cursor INTO rec;
        EXIT WHEN NOT FOUND;

        UPDATE bills
        SET status = 'OVERDUE',
            updated_at = CURRENT_TIMESTAMP
        WHERE id = rec.id;

        v_message := 'Dear ' || rec.customer_name || ', Your utility bill ' || rec.bill_number ||
                     ' of ' || rec.outstanding_balance || ' FRW is overdue. Please pay immediately.';

        INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
        VALUES (uuid_generate_v4(), rec.customer_id, v_message, 'OVERDUE_REMINDER', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
    END LOOP;
    CLOSE overdue_cursor;
END;
$$;
