-- =====================================================
-- V1: 초기 스키마 생성
-- =====================================================

-- 1. Users 테이블
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    last_login_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by BIGINT NOT NULL,
    updated_by BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    deleted_at TIMESTAMP WITH TIME ZONE,
    deleted_by BIGINT
);

CREATE UNIQUE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_status ON users(status);

-- 2. Audit Logs 테이블
CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id VARCHAR(100) NOT NULL,
    performed_by BIGINT NOT NULL,
    performed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    details TEXT,
    ip_address VARCHAR(45),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_audit_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_performer ON audit_logs(performed_by);
CREATE INDEX idx_audit_performed_at ON audit_logs(performed_at);

-- 3. Outbox Events 테이블
CREATE TABLE outbox_events (
    id BIGINT PRIMARY KEY,
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE,
    retry_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR(1000),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_outbox_status ON outbox_events(status);
CREATE INDEX idx_outbox_aggregate ON outbox_events(aggregate_type, aggregate_id);
CREATE INDEX idx_outbox_created ON outbox_events(created_at);

-- 4. Saga Executions 테이블
CREATE TABLE saga_executions (
    id BIGINT PRIMARY KEY,
    saga_name VARCHAR(100) NOT NULL,
    saga_id VARCHAR(100) NOT NULL,
    correlation_id VARCHAR(100),
    total_steps INT NOT NULL,
    current_step_index INT NOT NULL DEFAULT 0,
    last_completed_step_index INT NOT NULL DEFAULT -1,
    status VARCHAR(30) NOT NULL,
    context_data TEXT,
    metadata TEXT,
    error_message TEXT,
    recovery_attempts INT NOT NULL DEFAULT 0,
    compensation_started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by BIGINT NOT NULL,
    updated_by BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX idx_saga_executions_saga_id ON saga_executions(saga_id);
CREATE INDEX idx_saga_executions_status ON saga_executions(status);
CREATE INDEX idx_saga_executions_correlation_id ON saga_executions(correlation_id);
CREATE INDEX idx_saga_executions_status_updated ON saga_executions(status, updated_at);

-- 5. Saga Step Executions 테이블
CREATE TABLE saga_step_executions (
    id BIGINT PRIMARY KEY,
    saga_execution_id BIGINT NOT NULL,
    step_name VARCHAR(100) NOT NULL,
    step_index INT NOT NULL,
    status VARCHAR(30) NOT NULL,
    compensation_status VARCHAR(30) NOT NULL,
    input_data TEXT,
    output_data TEXT,
    error_message TEXT,
    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,
    compensation_started_at TIMESTAMP WITH TIME ZONE,
    compensation_completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by BIGINT NOT NULL,
    updated_by BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_saga_steps_execution_id ON saga_step_executions(saga_execution_id);
CREATE INDEX idx_saga_steps_status ON saga_step_executions(status);
CREATE INDEX idx_saga_steps_compensation_status ON saga_step_executions(compensation_status);
