CREATE TABLE assignment_history (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  request_id BIGINT NOT NULL,
  expert_id BIGINT NOT NULL,
  assignment_type VARCHAR(10) NOT NULL,
  reason VARCHAR(500) NOT NULL,
  assigned_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_assignment_history_request FOREIGN KEY (request_id) REFERENCES expert_requests (id)
    ON DELETE CASCADE,
  CONSTRAINT fk_assignment_history_expert FOREIGN KEY (expert_id) REFERENCES experts (id),
  CONSTRAINT ck_assignment_history_type CHECK (assignment_type IN ('AUTOMATIC', 'MANUAL'))
);

CREATE INDEX idx_assignment_history_request ON assignment_history (request_id, assigned_at);
CREATE INDEX idx_assignment_history_expert ON assignment_history (expert_id, assigned_at);
