CREATE TABLE experts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  phone VARCHAR(20) NULL,
  professional_license VARCHAR(20) NOT NULL UNIQUE,
  specialty VARCHAR(150) NOT NULL,
  certification_status VARCHAR(20) NULL,
  certification_expiry DATE NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT ck_experts_certification_status
    CHECK (certification_status IN ('VALID', 'IN_REVIEW', 'EXPIRED'))
);

CREATE TABLE expert_subjects (
  expert_id BIGINT NOT NULL,
  subject_code CHAR(3) NOT NULL,
  PRIMARY KEY (expert_id, subject_code),
  CONSTRAINT fk_expert_subjects_expert FOREIGN KEY (expert_id) REFERENCES experts (id) ON DELETE CASCADE,
  CONSTRAINT ck_expert_subjects_code CHECK (subject_code IN ('CIV', 'FAM', 'MER', 'PEN'))
);

CREATE INDEX idx_expert_subjects_code ON expert_subjects (subject_code);
