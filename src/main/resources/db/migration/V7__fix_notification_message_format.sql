-- Fix bill notification message to match exam format:
-- "Dear <CustomerName>, Your <Month/Year> utility bill of <Amount> FRW has been successfully processed."

CREATE OR REPLACE FUNCTION fn_bill_generated_notification()
RETURNS TRIGGER AS $$
DECLARE
    v_customer_name VARCHAR(255);
    v_message       TEXT;
    v_month_year    TEXT;
BEGIN
    SELECT full_name INTO v_customer_name FROM customers WHERE id = NEW.customer_id;

    v_month_year := TRIM(TO_CHAR(
        TO_DATE(NEW.billing_month::TEXT || '/' || NEW.billing_year::TEXT, 'MM/YYYY'),
        'FMMonth YYYY'));

    v_message := 'Dear ' || v_customer_name || ', Your ' || v_month_year ||
                 ' utility bill of ' || TRIM(TO_CHAR(NEW.total_amount, 'FM999999990.00')) ||
                 ' FRW has been successfully processed.';

    INSERT INTO notifications (id, customer_id, message, type, is_read, sent_at, created_at, updated_at)
    VALUES (LPAD(nextval('notification_id_seq')::TEXT, 3, '0'), NEW.customer_id, v_message,
            'BILL_GENERATED', FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
