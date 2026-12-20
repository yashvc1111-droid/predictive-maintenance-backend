-- Schema for the Predictive Maintenance backend.
-- Enums are stored as VARCHAR (with CHECK constraints) so they map to @Enumerated(EnumType.STRING).

CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'TECHNICIAN', 'VIEWER'))
);

CREATE TABLE machines (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    type       VARCHAR(50)  NOT NULL,
    location   VARCHAR(100),
    status     VARCHAR(20)  NOT NULL CHECK (status IN ('OPERATIONAL', 'UNDER_MAINTENANCE', 'OFFLINE')),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE sensor_readings (
    id                  BIGSERIAL        PRIMARY KEY,
    machine_id          BIGINT           NOT NULL REFERENCES machines (id),
    recorded_at         TIMESTAMPTZ      NOT NULL,
    cycle_no            INTEGER,
    sensor_values       JSONB,
    predicted_rul       DOUBLE PRECISION NOT NULL CHECK (predicted_rul >= 0),
    failure_probability DOUBLE PRECISION CHECK (failure_probability BETWEEN 0 AND 1)
);
CREATE INDEX idx_readings_machine_time ON sensor_readings (machine_id, recorded_at DESC);

CREATE TABLE alerts (
    id           BIGSERIAL    PRIMARY KEY,
    machine_id   BIGINT       NOT NULL REFERENCES machines (id),
    severity     VARCHAR(20)  NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    message      VARCHAR(500) NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    acknowledged BOOLEAN      NOT NULL DEFAULT FALSE
);
CREATE INDEX idx_alerts_machine ON alerts (machine_id);
CREATE INDEX idx_alerts_severity_ack ON alerts (severity, acknowledged);

CREATE TABLE work_orders (
    id          BIGSERIAL   PRIMARY KEY,
    machine_id  BIGINT      NOT NULL REFERENCES machines (id),
    alert_id    BIGINT      REFERENCES alerts (id),
    assigned_to BIGINT      REFERENCES users (id),
    status      VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'ASSIGNED', 'IN_PROGRESS', 'CLOSED')),
    priority    VARCHAR(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    notes       TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at   TIMESTAMPTZ
);
CREATE INDEX idx_work_orders_machine_status ON work_orders (machine_id, status);
CREATE INDEX idx_work_orders_status ON work_orders (status);

-- Audit trail: one row per status change (old_status is NULL for the creation row).
CREATE TABLE work_order_history (
    id            BIGSERIAL    PRIMARY KEY,
    work_order_id BIGINT       NOT NULL REFERENCES work_orders (id),
    old_status    VARCHAR(20),
    new_status    VARCHAR(20)  NOT NULL,
    changed_by    VARCHAR(50)  NOT NULL,
    changed_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_wo_history_work_order ON work_order_history (work_order_id);
