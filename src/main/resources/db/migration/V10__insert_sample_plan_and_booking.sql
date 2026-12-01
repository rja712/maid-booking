INSERT INTO plan (id, customer_id, maid_id, service_type, booking_type, status, created_at) VALUES
    ('plan-001', 'customer-001', 'maid-001', 'CLEANING', 'SCHEDULED', 'CONFIRMED', TIMESTAMP '2026-12-02 10:00:00');

INSERT INTO booking (id, plan_id, start_time, end_time, amount, status) VALUES
    ('booking-001', 'plan-001', TIMESTAMP '2026-12-07 10:00:00', TIMESTAMP '2026-12-07 12:00:00', 500.00, 'CONFIRMED');
