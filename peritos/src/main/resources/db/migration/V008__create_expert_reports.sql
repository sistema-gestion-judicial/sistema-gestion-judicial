CREATE TABLE expert_reports (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL UNIQUE,
  expert_id BIGINT NOT NULL,
  methodology TEXT NULL,
  answers TEXT NULL,
  conclusion TEXT NULL,
  draft BOOLEAN NOT NULL DEFAULT TRUE,
  issued_at DATETIME NULL,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_reports_request FOREIGN KEY (request_id) REFERENCES expert_requests (id),
  CONSTRAINT fk_expert_reports_expert FOREIGN KEY (expert_id) REFERENCES experts (id),
  CONSTRAINT ck_expert_reports_issued CHECK (draft = (issued_at IS NULL))
);

CREATE INDEX idx_expert_reports_expert ON expert_reports (expert_id);

CREATE TABLE expert_report_evidence (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_id BIGINT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  format VARCHAR(4) NOT NULL,
  size_bytes INT NOT NULL,
  stored_path VARCHAR(500) NOT NULL,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_report_evidence_report FOREIGN KEY (report_id) REFERENCES expert_reports (id),
  CONSTRAINT ck_expert_report_evidence_format CHECK (format IN ('PDF', 'PNG', 'JPG', 'ZIP'))
);

CREATE INDEX idx_expert_report_evidence_report ON expert_report_evidence (report_id);

CREATE TABLE report_deliveries (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  report_id BIGINT NOT NULL UNIQUE,
  status VARCHAR(20) NOT NULL,
  attempts INT NOT NULL DEFAULT 0,
  receipt VARCHAR(100) NULL,
  delivered_at DATETIME NULL,
  CONSTRAINT fk_report_deliveries_report FOREIGN KEY (report_id) REFERENCES expert_reports (id),
  CONSTRAINT ck_report_deliveries_status CHECK (status IN ('NOT_GENERATED', 'PENDING_DELIVERY', 'SENDING',
    'DELIVERED', 'RETRY_ERROR'))
);
