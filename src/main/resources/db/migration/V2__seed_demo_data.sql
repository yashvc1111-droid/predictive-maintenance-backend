-- DEMO DATA ONLY. Do not run this migration against a real/production database.
-- All four demo users share the password:  ChangeMe123!   (stored as a BCrypt hash, never plain text)
-- Usernames: admin, tech1, tech2, viewer

INSERT INTO users (id, username, password_hash, role) VALUES
    (1, 'admin',  '$2a$10$ch71Aodr0Za3K2LOP1m/6uf0aNSMc25Oar7LIMuQ/TAHiKgnosWsy', 'ADMIN'),
    (2, 'tech1',  '$2a$10$ch71Aodr0Za3K2LOP1m/6uf0aNSMc25Oar7LIMuQ/TAHiKgnosWsy', 'TECHNICIAN'),
    (3, 'tech2',  '$2a$10$ch71Aodr0Za3K2LOP1m/6uf0aNSMc25Oar7LIMuQ/TAHiKgnosWsy', 'TECHNICIAN'),
    (4, 'viewer', '$2a$10$ch71Aodr0Za3K2LOP1m/6uf0aNSMc25Oar7LIMuQ/TAHiKgnosWsy', 'VIEWER');

INSERT INTO machines (id, name, type, location, status) VALUES
    (1, 'Turbofan Engine A1', 'Turbofan Engine', 'Test Cell 1', 'OPERATIONAL'),
    (2, 'Turbofan Engine A2', 'Turbofan Engine', 'Test Cell 1', 'OPERATIONAL'),
    (3, 'Turbofan Engine B1', 'Turbofan Engine', 'Test Cell 2', 'OPERATIONAL'),
    (4, 'Compressor C1',      'Compressor',      'Plant Floor', 'UNDER_MAINTENANCE');

-- Machine 1 degrading over time, machine 2 healthy (values are made-up demo numbers)
INSERT INTO sensor_readings (machine_id, recorded_at, cycle_no, sensor_values, predicted_rul, failure_probability) VALUES
    (1, now() - interval '3 hours', 120, '{"sensor_2": 642.1, "sensor_3": 1589.7}', 80.0, 0.05),
    (1, now() - interval '2 hours', 150, '{"sensor_2": 643.0, "sensor_3": 1593.2}', 48.0, 0.20),
    (1, now() - interval '1 hours', 170, '{"sensor_2": 644.2, "sensor_3": 1598.9}', 28.0, 0.55),
    (2, now() - interval '1 hours', 60,  '{"sensor_2": 641.8, "sensor_3": 1586.1}', 140.0, 0.01);

-- One existing HIGH alert on machine 3 with an OPEN work order, so the dashboard is not empty
INSERT INTO alerts (id, machine_id, severity, message, created_at, acknowledged) VALUES
    (1, 3, 'HIGH', 'Demo alert: predicted RUL 14.0 cycles is below threshold 30 (severity HIGH)', now() - interval '30 minutes', FALSE);

INSERT INTO work_orders (id, machine_id, alert_id, assigned_to, status, priority, notes, created_at) VALUES
    (1, 3, 1, NULL, 'OPEN', 'HIGH', NULL, now() - interval '30 minutes');

INSERT INTO work_order_history (work_order_id, old_status, new_status, changed_by, changed_at) VALUES
    (1, NULL, 'OPEN', 'system', now() - interval '30 minutes');

-- Explicit ids were used above, so move the sequences past them to avoid duplicate-key errors later
SELECT setval(pg_get_serial_sequence('users', 'id'),       (SELECT MAX(id) FROM users));
SELECT setval(pg_get_serial_sequence('machines', 'id'),    (SELECT MAX(id) FROM machines));
SELECT setval(pg_get_serial_sequence('alerts', 'id'),      (SELECT MAX(id) FROM alerts));
SELECT setval(pg_get_serial_sequence('work_orders', 'id'), (SELECT MAX(id) FROM work_orders));
