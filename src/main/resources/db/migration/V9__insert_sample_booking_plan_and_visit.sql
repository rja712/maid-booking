INSERT INTO booking_plan (customer_id, maid_id, service_type, booking_type, status, cron_expression, start_date, end_date, created_at, hold_expires_at) VALUES
    ('customer-001', 1, 'CLEANING', 'SCHEDULED', 'CONFIRMED', '0 0 10 7 12 *', DATE '2026-12-07', DATE '2026-12-07', TIMESTAMP '2026-12-02 10:00:00', TIMESTAMP '2026-12-02 10:15:00');

INSERT INTO booking_visit (booking_plan_id, start_time, end_time, amount, status) VALUES
    (1, TIMESTAMP '2026-12-07 10:00:00', TIMESTAMP '2026-12-07 12:00:00', 500.00, 'BOOKED');

INSERT INTO payment (booking_plan_id, method, amount, status, direction, idempotency_key, gateway_reference, created_at) VALUES
    (1, 'UPI', 500.00, 'SUCCESS', 'INBOUND', 'seed-payment-1', 'MOCK-seed-1', TIMESTAMP '2026-12-02 10:05:00');
