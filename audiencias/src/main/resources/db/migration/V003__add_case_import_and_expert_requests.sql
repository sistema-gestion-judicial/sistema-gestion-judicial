-- Integration with the other systems (#65, #66):
-- the case files Oficialía declared admissible are imported into cases, with the desk Oficialía gave them,
-- and the expert requests sent to Peritos are kept here with the report Peritos sends back.
-- plaintiff_contact_phone is the phone an anonymous plaintiff left in Oficialía to be summoned.
-- resolution_reported_at says when Oficialía learned that the first instance was resolved (DFR 3.6).

ALTER TABLE cases
    ADD COLUMN plaintiff_contact_phone VARCHAR(20) NULL AFTER plaintiff,
    ADD COLUMN desk_name     VARCHAR(50) NULL AFTER plaintiff_contact_phone,
    ADD COLUMN received_date DATE        NULL AFTER desk_name,
    ADD COLUMN imported_at   DATETIME    NULL AFTER compiled_at,
    ADD COLUMN resolution_reported_at DATETIME NULL AFTER imported_at;

CREATE TABLE expert_requests (
    id                 INT AUTO_INCREMENT PRIMARY KEY,
    case_id            INT          NOT NULL,
    idempotency_key    VARCHAR(100) NOT NULL UNIQUE,
    specialty          VARCHAR(150) NOT NULL,
    justification      TEXT         NOT NULL,
    requested_by       VARCHAR(150) NOT NULL,
    created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    folio              VARCHAR(20)  NULL UNIQUE,
    status             VARCHAR(20)  NOT NULL DEFAULT 'NOT_SENT',
    status_label       VARCHAR(60)  NULL,
    last_error         VARCHAR(255) NULL,
    report_issued_at   DATETIME     NULL,
    report_methodology TEXT         NULL,
    report_answers     TEXT         NULL,
    report_conclusion  TEXT         NULL,
    report_confirmed   TINYINT(1)   NOT NULL DEFAULT 0,
    CONSTRAINT fk_expert_request_case FOREIGN KEY (case_id) REFERENCES cases (id)
        ON UPDATE CASCADE ON DELETE CASCADE
);

CREATE INDEX idx_expert_requests_case ON expert_requests (case_id);
CREATE INDEX idx_expert_requests_status ON expert_requests (status);
