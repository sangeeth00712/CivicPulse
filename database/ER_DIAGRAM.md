# CivicPulse Database ER Diagram

This ER diagram reflects the Flyway `V1__init_schema.sql` schema.

```mermaid
erDiagram
    departments ||--o{ users : "employs_worker"
    departments ||--o{ categories : "default_routes"
    departments ||--o{ issues : "handles"
    departments ||--o{ assignments : "owns_assignment"

    users ||--o{ issues : "reports"
    users ||--o{ issues : "assigned_worker"
    users ||--o{ assignments : "worker"
    users ||--o{ assignments : "assigned_by"
    users ||--o{ issue_images : "uploads"
    users ||--o{ issue_history : "changes_status"
    users ||--o{ notifications : "receives"
    users ||--o{ feedback : "submits"
    users ||--o{ issue_supporters : "supports"
    users ||--o{ import_batches : "imports"
    users ||--o{ audit_logs : "performs"

    categories ||--o{ issues : "classifies"
    areas ||--o{ issues : "contains"
    data_sources ||--o{ issues : "originates"
    data_sources ||--o{ import_batches : "targets"
    import_batches ||--o{ issues : "ingests"

    issues ||--o{ issue_images : "evidenced_by"
    issues ||--o{ assignments : "tracked_by"
    issues ||--o{ issue_history : "logs"
    issues ||--o{ escalations : "escalates_to"
    issues ||--o{ notifications : "triggers"
    issues ||--o| feedback : "verified_by"
    issues ||--o{ issue_supporters : "backed_by"
    issues ||--o{ incident_relations : "source"
    issues ||--o{ incident_relations : "target"
```
