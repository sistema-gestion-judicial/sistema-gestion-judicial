CREATE TABLE expert_requests (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  folio VARCHAR(20) NOT NULL UNIQUE,
  source_request_id VARCHAR(60) NULL,
  idempotency_key VARCHAR(100) NOT NULL UNIQUE,
  case_file_number VARCHAR(20) NOT NULL,
  subject_code CHAR(3) NOT NULL,
  specialty VARCHAR(150) NOT NULL,
  justification VARCHAR(2000) NOT NULL,
  status VARCHAR(20) NOT NULL,
  expert_id BIGINT NULL,
  next_hearing_at DATETIME NULL,
  return_reason VARCHAR(500) NULL,
  received_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_requests_expert FOREIGN KEY (expert_id) REFERENCES experts (id),
  CONSTRAINT ck_expert_requests_subject CHECK (subject_code IN ('CIV', 'FAM', 'MER', 'PEN')),
  CONSTRAINT ck_expert_requests_status CHECK (status IN ('RECEIVED', 'RETURNED', 'PENDING', 'ASSIGNED',
    'IN_PROGRESS', 'CONCLUDED', 'CANCELLED'))
);

CREATE INDEX idx_expert_requests_status ON expert_requests (status);
CREATE INDEX idx_expert_requests_expert ON expert_requests (expert_id);
CREATE INDEX idx_expert_requests_case_file ON expert_requests (case_file_number);

CREATE TABLE expert_request_annexes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  size_bytes INT NOT NULL,
  stored_path VARCHAR(500) NOT NULL,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_request_annexes_request FOREIGN KEY (request_id) REFERENCES expert_requests (id)
    ON DELETE CASCADE
);

CREATE INDEX idx_expert_request_annexes_request ON expert_request_annexes (request_id);

CREATE TABLE expert_request_sequences (
  year SMALLINT UNSIGNED NOT NULL PRIMARY KEY,
  last_sequence INT UNSIGNED NOT NULL
);
