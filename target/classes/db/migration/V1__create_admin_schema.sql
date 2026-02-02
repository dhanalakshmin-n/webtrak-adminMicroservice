-- Admin schema: projects, allocation, bench. One manager per project; allocation preserves history.
CREATE SCHEMA IF NOT EXISTS admin_schema;

CREATE TABLE admin_schema.projects (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(255) NOT NULL,
    manager_user_id BIGINT,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE admin_schema.allocations (
    id              BIGSERIAL PRIMARY KEY,
    project_id      BIGINT NOT NULL REFERENCES admin_schema.projects(id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL,
    role            VARCHAR(50),
    start_date      DATE NOT NULL,
    end_date        DATE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Bench: system-managed only
CREATE TABLE admin_schema.bench_entries (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    start_date      DATE NOT NULL,
    end_date        DATE,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_allocations_project ON admin_schema.allocations(project_id);
CREATE INDEX idx_allocations_user ON admin_schema.allocations(user_id);
CREATE INDEX idx_bench_user ON admin_schema.bench_entries(user_id);
