# CivicPulse Data Dictionary (V1 Schema)

All timestamp columns use UTC `DATETIME(6)`.

| Table | Purpose | Key Constraints & Indexes |
|---|---|---|
| `departments` | Municipal maintenance departments | `PK(id)`, `UNIQUE(code)`, `UNIQUE(name)` |
| `users` | Citizens, administrators, maintenance workers | `PK(id)`, `UNIQUE(email)`, `FK(department_id)`, `IDX(role, active)` |
| `categories` | Standardized issue categories mapped to default departments | `PK(id)`, `UNIQUE(code)`, `FK(default_department_id)` |
| `areas` | Predefined geographic zones (Hanamkonda, Kazipet, Warangal, Subedari, Naim Nagar) | `PK(id)`, `UNIQUE(name)` |
| `tracking_sequences` | Concurrency-safe yearly counter for `CP-YYYY-NNNNNN` | `PK(seq_year)` |
| `data_sources` | Origin tracking with explicit `is_synthetic` flag | `PK(id)`, `UNIQUE(code)` |
| `import_batches` | CSV upload tracking and SHA-256 duplicate import guard | `PK(id)`, `UNIQUE(file_sha256)`, `FK(data_source_id, uploaded_by)` |
| `issues` | Core infrastructure complaint & incident records | `PK(id)`, `UNIQUE(tracking_id)`, `version` optimistic lock, indexes on status/category/dept/area/coords/synthetic/deadline |
| `issue_images` | Metadata for before/after repair photographs stored outside web root | `PK(id)`, `UNIQUE(stored_filename)`, `FK(issue_id, uploaded_by)` |
| `assignments` | Worker assignment and reassignment records | `PK(id)`, `version` optimistic lock, `FK(issue_id, worker_id, assigned_by, department_id)` |
| `issue_history` | Immutable audit trail of status transitions | `PK(id)`, `FK(issue_id, changed_by)`, `IDX(issue_id, changed_at)` |
| `escalations` | SLA breach escalation records (1 per issue per level) | `PK(id)`, `UNIQUE(issue_id, escalation_level)` |
| `notifications` | User-scoped in-app notifications | `PK(id)`, `IDX(user_id, is_read, created_at)` |
| `feedback` | Citizen resolution confirmation & rating (1 per issue) | `PK(id)`, `UNIQUE(issue_id)` |
| `issue_supporters` | One-support-per-citizen-per-issue records | `PK(id)`, `UNIQUE(issue_id, user_id)` |
| `incident_relations` | Stored cross-area similarity & duplicate candidate links | `PK(id)`, `UNIQUE(source_issue_id, target_issue_id, relation_type)` |
| `audit_logs` | Security and administrative action audit trail | `PK(id)`, `IDX(entity_type, entity_id)`, `IDX(created_at)` |
| `priority_config` | Configurable scoring weights, SLA hours, duplicate radius, similarity threshold | `PK(id)`, `FK(updated_by)` |
