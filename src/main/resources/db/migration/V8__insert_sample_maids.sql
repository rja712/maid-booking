INSERT INTO maid (government_id, name, gender, locality, price_per_hour, rating) VALUES
    ('100000000001', 'Asha',   'FEMALE', 'Koramangala', 250.00, 4.8),
    ('100000000002', 'Bina',   'FEMALE', 'Koramangala', 200.00, 4.2),
    ('100000000003', 'Chetan', 'MALE',   'Indiranagar', 300.00, 4.5),
    ('100000000004', 'Divya',  'FEMALE', 'HSR Layout',  180.00, 3.9),
    ('100000000005', 'Esha',   'FEMALE', 'Koramangala', 220.00, 4.6);

INSERT INTO maid_service_type (maid_id, service_type) VALUES
    (1, 'CLEANING'),
    (1, 'DISHWASHING'),
    (2, 'CLEANING'),
    (3, 'COOKING'),
    (3, 'CLEANING'),
    (4, 'DISHWASHING'),
    (5, 'COOKING'),
    (5, 'CLEANING');

INSERT INTO maid_working_hours (maid_id, day_of_week, start_time, end_time) VALUES
    (1, 'MONDAY',    '09:00:00', '17:00:00'),
    (1, 'TUESDAY',   '09:00:00', '17:00:00'),
    (1, 'WEDNESDAY', '09:00:00', '17:00:00'),
    (1, 'THURSDAY',  '09:00:00', '17:00:00'),
    (1, 'FRIDAY',    '09:00:00', '17:00:00'),
    (2, 'MONDAY',    '08:00:00', '14:00:00'),
    (2, 'TUESDAY',   '08:00:00', '14:00:00'),
    (2, 'WEDNESDAY', '08:00:00', '14:00:00'),
    (2, 'THURSDAY',  '08:00:00', '14:00:00'),
    (2, 'FRIDAY',    '08:00:00', '14:00:00'),
    (2, 'SATURDAY',  '08:00:00', '14:00:00'),
    (3, 'MONDAY',    '14:00:00', '20:00:00'),
    (3, 'TUESDAY',   '14:00:00', '20:00:00'),
    (3, 'WEDNESDAY', '14:00:00', '20:00:00'),
    (3, 'THURSDAY',  '14:00:00', '20:00:00'),
    (3, 'FRIDAY',    '14:00:00', '20:00:00'),
    (4, 'SATURDAY',  '09:00:00', '18:00:00'),
    (4, 'SUNDAY',    '09:00:00', '18:00:00'),
    (5, 'MONDAY',    '09:00:00', '21:00:00'),
    (5, 'TUESDAY',   '09:00:00', '21:00:00'),
    (5, 'WEDNESDAY', '09:00:00', '21:00:00'),
    (5, 'THURSDAY',  '09:00:00', '21:00:00'),
    (5, 'FRIDAY',    '09:00:00', '21:00:00'),
    (5, 'SATURDAY',  '09:00:00', '21:00:00'),
    (5, 'SUNDAY',    '09:00:00', '21:00:00');
