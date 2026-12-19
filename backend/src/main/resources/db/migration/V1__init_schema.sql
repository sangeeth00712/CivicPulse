-- ============================================================================
-- CivicPulse V1 Initial Relational Schema
-- Compatible with MySQL 9.5 and H2 (MODE=MySQL) for test verification
-- All timestamps stored in UTC DATETIME(6)
-- ============================================================================

CREATE TABLE departments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_departments_code UNIQUE (code),
    CONSTRAINT uk_departments_name UNIQUE (name)
);

CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(30),
    role VARCHAR(30) NOT NULL,
    department_id BIGINT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    token_version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE TABLE categories (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    default_department_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_categories_code UNIQUE (code),
    CONSTRAINT fk_categories_department FOREIGN KEY (default_department_id) REFERENCES departments (id)
);

CREATE TABLE areas (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    city VARCHAR(120) NOT NULL,
    center_lat DECIMAL(10, 7) NOT NULL,
    center_lng DECIMAL(10, 7) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_areas_name UNIQUE (name)
);

CREATE TABLE tracking_sequences (
    seq_year INT NOT NULL PRIMARY KEY,
    next_val BIGINT NOT NULL
);

CREATE TABLE data_sources (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(60) NOT NULL,
    name VARCHAR(150) NOT NULL,
    source_type VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    is_synthetic BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_data_sources_code UNIQUE (code)
);

CREATE TABLE import_batches (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    data_source_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_sha256 VARCHAR(64) NOT NULL,
    total_rows INT NOT NULL DEFAULT 0,
    inserted_rows INT NOT NULL DEFAULT 0,
    skipped_rows INT NOT NULL DEFAULT 0,
    failed_rows INT NOT NULL DEFAULT 0,
    status VARCHAR(30) NOT NULL,
    error_summary TEXT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_import_batches_sha256 UNIQUE (file_sha256),
    CONSTRAINT fk_import_batches_source FOREIGN KEY (data_source_id) REFERENCES data_sources (id),
    CONSTRAINT fk_import_batches_user FOREIGN KEY (uploaded_by) REFERENCES users (id)
);

CREATE TABLE issues (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    tracking_id VARCHAR(30) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    category_id BIGINT NOT NULL,
    area_id BIGINT,
    area_name VARCHAR(120) NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    data_source_id BIGINT NOT NULL,
    import_batch_id BIGINT,
    reporter_id BIGINT,
    reporter_label VARCHAR(120),
    verification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    severity_score INT,
    urgency_score INT,
    impact_score INT,
    priority_score DECIMAL(5, 2),
    priority_level VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    priority_overridden BOOLEAN NOT NULL DEFAULT FALSE,
    department_id BIGINT NOT NULL,
    assigned_worker_id BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    support_count INT NOT NULL DEFAULT 0,
    is_synthetic BOOLEAN NOT NULL DEFAULT FALSE,
    reported_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    verified_at DATETIME(6),
    resolution_deadline DATETIME(6),
    resolved_at DATETIME(6),
    closed_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_issues_tracking_id UNIQUE (tracking_id),
    CONSTRAINT fk_issues_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT fk_issues_area FOREIGN KEY (area_id) REFERENCES areas (id),
    CONSTRAINT fk_issues_source FOREIGN KEY (data_source_id) REFERENCES data_sources (id),
    CONSTRAINT fk_issues_batch FOREIGN KEY (import_batch_id) REFERENCES import_batches (id),
    CONSTRAINT fk_issues_reporter FOREIGN KEY (reporter_id) REFERENCES users (id),
    CONSTRAINT fk_issues_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_issues_worker FOREIGN KEY (assigned_worker_id) REFERENCES users (id)
);

CREATE TABLE issue_images (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    uploaded_by BIGINT,
    image_stage VARCHAR(30) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    sha256_hash VARCHAR(64) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_issue_images_stored UNIQUE (stored_filename),
    CONSTRAINT fk_issue_images_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_issue_images_user FOREIGN KEY (uploaded_by) REFERENCES users (id)
);

CREATE TABLE assignments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    worker_id BIGINT NOT NULL,
    assigned_by BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    notes VARCHAR(500),
    assigned_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at DATETIME(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_assignments_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_assignments_worker FOREIGN KEY (worker_id) REFERENCES users (id),
    CONSTRAINT fk_assignments_admin FOREIGN KEY (assigned_by) REFERENCES users (id),
    CONSTRAINT fk_assignments_department FOREIGN KEY (department_id) REFERENCES departments (id)
);

CREATE TABLE issue_history (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    previous_status VARCHAR(30),
    new_status VARCHAR(30) NOT NULL,
    changed_by BIGINT,
    remarks TEXT,
    changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_issue_history_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_issue_history_user FOREIGN KEY (changed_by) REFERENCES users (id)
);

CREATE TABLE escalations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    escalation_level INT NOT NULL DEFAULT 1,
    overdue_minutes BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    escalated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_by BIGINT,
    acknowledged_at DATETIME(6),
    CONSTRAINT uk_escalations_issue_level UNIQUE (issue_id, escalation_level),
    CONSTRAINT fk_escalations_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_escalations_ack_user FOREIGN KEY (acknowledged_by) REFERENCES users (id)
);

CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    issue_id BIGINT,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    read_at DATETIME(6),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_notifications_issue FOREIGN KEY (issue_id) REFERENCES issues (id)
);

CREATE TABLE feedback (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    citizen_id BIGINT,
    rating INT NOT NULL,
    comments TEXT,
    resolution_confirmed BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_feedback_issue UNIQUE (issue_id),
    CONSTRAINT fk_feedback_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_feedback_citizen FOREIGN KEY (citizen_id) REFERENCES users (id)
);

CREATE TABLE issue_supporters (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    issue_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_issue_supporters_unique UNIQUE (issue_id, user_id),
    CONSTRAINT fk_supporters_issue FOREIGN KEY (issue_id) REFERENCES issues (id),
    CONSTRAINT fk_supporters_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE incident_relations (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    source_issue_id BIGINT NOT NULL,
    target_issue_id BIGINT NOT NULL,
    relation_type VARCHAR(40) NOT NULL,
    similarity_score DECIMAL(5, 2),
    distance_meters DECIMAL(10, 2),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_incident_relations UNIQUE (source_issue_id, target_issue_id, relation_type),
    CONSTRAINT fk_relations_source FOREIGN KEY (source_issue_id) REFERENCES issues (id),
    CONSTRAINT fk_relations_target FOREIGN KEY (target_issue_id) REFERENCES issues (id)
);

CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    actor_id BIGINT,
    actor_email VARCHAR(180),
    action_type VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80) NOT NULL,
    details TEXT,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_id) REFERENCES users (id)
);

CREATE TABLE priority_config (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    severity_weight DECIMAL(4, 2) NOT NULL DEFAULT 0.50,
    urgency_weight DECIMAL(4, 2) NOT NULL DEFAULT 0.30,
    impact_weight DECIMAL(4, 2) NOT NULL DEFAULT 0.20,
    critical_sla_hours INT NOT NULL DEFAULT 6,
    high_sla_hours INT NOT NULL DEFAULT 24,
    medium_sla_hours INT NOT NULL DEFAULT 48,
    low_sla_hours INT NOT NULL DEFAULT 72,
    duplicate_radius_meters INT NOT NULL DEFAULT 50,
    similarity_threshold DECIMAL(5, 2) NOT NULL DEFAULT 75.00,
    test_mode_short_sla BOOLEAN NOT NULL DEFAULT FALSE,
    updated_by BIGINT,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_priority_config_user FOREIGN KEY (updated_by) REFERENCES users (id)
);

-- Indexes for frequent analytical, workflow, and geospatial queries
CREATE INDEX idx_users_role_active ON users (role, active);
CREATE INDEX idx_issues_status ON issues (status);
CREATE INDEX idx_issues_category ON issues (category_id);
CREATE INDEX idx_issues_department ON issues (department_id);
CREATE INDEX idx_issues_area ON issues (area_id);
CREATE INDEX idx_issues_reported_at ON issues (reported_at);
CREATE INDEX idx_issues_coords ON issues (latitude, longitude);
CREATE INDEX idx_issues_synthetic_status ON issues (is_synthetic, status);
CREATE INDEX idx_issues_worker_status ON issues (assigned_worker_id, status);
CREATE INDEX idx_issues_deadline_status ON issues (resolution_deadline, status);
CREATE INDEX idx_issue_history_issue_time ON issue_history (issue_id, changed_at);
CREATE INDEX idx_notifications_user_read ON notifications (user_id, is_read, created_at);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at);
