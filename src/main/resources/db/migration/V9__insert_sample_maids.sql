INSERT INTO maid (id, name, gender, locality, price_per_hour, rating) VALUES
    ('maid-001', 'Asha',   'FEMALE', 'Koramangala', 250.00, 4.8),
    ('maid-002', 'Bina',   'FEMALE', 'Koramangala', 200.00, 4.2),
    ('maid-003', 'Chetan', 'MALE',   'Indiranagar', 300.00, 4.5),
    ('maid-004', 'Divya',  'FEMALE', 'HSR Layout',  180.00, 3.9),
    ('maid-005', 'Esha',   'FEMALE', 'Koramangala', 220.00, 4.6);

INSERT INTO maid_service_type (maid_id, service_type) VALUES
    ('maid-001', 'CLEANING'),
    ('maid-001', 'DISHWASHING'),
    ('maid-002', 'CLEANING'),
    ('maid-003', 'COOKING'),
    ('maid-003', 'CLEANING'),
    ('maid-004', 'DISHWASHING'),
    ('maid-005', 'COOKING'),
    ('maid-005', 'CLEANING');

INSERT INTO maid_availability_window (maid_id, day_of_week, start_time, end_time) VALUES
    ('maid-001', 'MONDAY',    '09:00:00', '17:00:00'),
    ('maid-001', 'TUESDAY',   '09:00:00', '17:00:00'),
    ('maid-001', 'WEDNESDAY', '09:00:00', '17:00:00'),
    ('maid-001', 'THURSDAY',  '09:00:00', '17:00:00'),
    ('maid-001', 'FRIDAY',    '09:00:00', '17:00:00'),
    ('maid-002', 'MONDAY',    '08:00:00', '14:00:00'),
    ('maid-002', 'TUESDAY',   '08:00:00', '14:00:00'),
    ('maid-002', 'WEDNESDAY', '08:00:00', '14:00:00'),
    ('maid-002', 'THURSDAY',  '08:00:00', '14:00:00'),
    ('maid-002', 'FRIDAY',    '08:00:00', '14:00:00'),
    ('maid-002', 'SATURDAY',  '08:00:00', '14:00:00'),
    ('maid-003', 'MONDAY',    '14:00:00', '20:00:00'),
    ('maid-003', 'TUESDAY',   '14:00:00', '20:00:00'),
    ('maid-003', 'WEDNESDAY', '14:00:00', '20:00:00'),
    ('maid-003', 'THURSDAY',  '14:00:00', '20:00:00'),
    ('maid-003', 'FRIDAY',    '14:00:00', '20:00:00'),
    ('maid-004', 'SATURDAY',  '09:00:00', '18:00:00'),
    ('maid-004', 'SUNDAY',    '09:00:00', '18:00:00'),
    ('maid-005', 'MONDAY',    '09:00:00', '21:00:00'),
    ('maid-005', 'TUESDAY',   '09:00:00', '21:00:00'),
    ('maid-005', 'WEDNESDAY', '09:00:00', '21:00:00'),
    ('maid-005', 'THURSDAY',  '09:00:00', '21:00:00'),
    ('maid-005', 'FRIDAY',    '09:00:00', '21:00:00'),
    ('maid-005', 'SATURDAY',  '09:00:00', '21:00:00'),
    ('maid-005', 'SUNDAY',    '09:00:00', '21:00:00');
