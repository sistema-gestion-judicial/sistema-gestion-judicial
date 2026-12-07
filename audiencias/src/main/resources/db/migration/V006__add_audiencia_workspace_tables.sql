-- Real persistence for the hearing workspace tabs (Verbatim, Acta, Outcome, Reschedule requests,
-- Document uploads, Audit trail) and Lawyer Notifications.

ALTER TABLE case_documents
    ADD COLUMN doc_kind VARCHAR(30) NOT NULL DEFAULT 'ACTUACION' AFTER sequence_number,
    ADD COLUMN file_name VARCHAR(255) NULL AFTER doc_kind,
    ADD COLUMN file_size BIGINT NULL AFTER file_name,
    ADD COLUMN storage_path VARCHAR(500) NULL AFTER file_size,
    ADD COLUMN uploaded_by VARCHAR(150) NULL AFTER storage_path;

CREATE TABLE hearing_verbatims (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    case_id    INT         NOT NULL UNIQUE,
    content    LONGTEXT    NOT NULL,
    version    INT         NOT NULL DEFAULT 1,
    status     VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    updated_by VARCHAR(150) NULL,
    updated_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_verbatim_case FOREIGN KEY (case_id) REFERENCES cases (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE hearing_outcomes (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    case_id       INT          NOT NULL UNIQUE,
    outcome_type  VARCHAR(30)  NOT NULL,
    outcome_label VARCHAR(80)  NOT NULL,
    description   TEXT         NOT NULL,
    recorded_by   VARCHAR(150) NOT NULL,
    recorded_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_outcome_case FOREIGN KEY (case_id) REFERENCES cases (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE TABLE reschedule_requests (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    case_id        INT          NOT NULL,
    hearing_type   VARCHAR(80)  NOT NULL,
    requested_date DATETIME     NOT NULL,
    status         VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    requested_by   VARCHAR(150) NOT NULL,
    requested_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at    DATETIME     NULL,
    CONSTRAINT fk_reschedule_case FOREIGN KEY (case_id) REFERENCES cases (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_reschedule_case_status ON reschedule_requests (case_id, status);

CREATE TABLE case_audit_log (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    case_id     INT          NOT NULL,
    occurred_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_name  VARCHAR(150) NOT NULL,
    action      VARCHAR(80)  NOT NULL,
    detail      VARCHAR(500) NOT NULL,
    CONSTRAINT fk_audit_case FOREIGN KEY (case_id) REFERENCES cases (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_case_audit_case_time ON case_audit_log (case_id, occurred_at);

CREATE TABLE notifications (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT          NOT NULL,
    case_number VARCHAR(20)  NULL,
    notif_type  VARCHAR(40)  NOT NULL,
    title       VARCHAR(150) NOT NULL,
    message     VARCHAR(500) NOT NULL,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_read     TINYINT(1)   NOT NULL DEFAULT 0,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_read ON notifications (user_id, is_read, created_at);
