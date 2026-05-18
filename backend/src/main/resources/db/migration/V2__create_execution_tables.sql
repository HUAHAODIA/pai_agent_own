-- V2__create_execution_tables.sql
-- PaiAgent Execution tables

CREATE TABLE execution (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    input_variables JSON,
    output_variables JSON,
    node_states JSON,
    thread_id VARCHAR(100),
    started_at DATETIME,
    completed_at DATETIME,
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_execution_workflow FOREIGN KEY (workflow_id) REFERENCES workflow(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE execution_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    execution_id BIGINT NOT NULL,
    node_key VARCHAR(100),
    level VARCHAR(10) NOT NULL,
    message TEXT NOT NULL,
    detail_json JSON,
    timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_execution FOREIGN KEY (execution_id) REFERENCES execution(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_exec_workflow ON execution(workflow_id);
CREATE INDEX idx_exec_status ON execution(status);
CREATE INDEX idx_log_execution ON execution_log(execution_id);
