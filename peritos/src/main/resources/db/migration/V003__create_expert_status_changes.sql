CREATE TABLE expert_status_changes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  expert_id BIGINT NOT NULL,
  active BOOLEAN NOT NULL,
  reason VARCHAR(500) NOT NULL,
  changed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_status_changes_expert FOREIGN KEY (expert_id) REFERENCES experts (id) ON DELETE CASCADE
);

CREATE INDEX idx_expert_status_changes_expert ON expert_status_changes (expert_id, changed_at);
