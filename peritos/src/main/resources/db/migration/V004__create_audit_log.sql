CREATE TABLE audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  occurred_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  actor_type VARCHAR(10) NOT NULL,
  actor_name VARCHAR(160) NULL,
  action VARCHAR(40) NOT NULL,
  entity_type VARCHAR(30) NOT NULL,
  entity_id VARCHAR(40) NOT NULL,
  entity_label VARCHAR(200) NULL,
  folio VARCHAR(20) NULL,
  status VARCHAR(20) NULL,
  reason VARCHAR(500) NULL,
  CONSTRAINT ck_audit_log_actor CHECK (actor_type IN ('USER', 'SYSTEM', 'API_CLIENT'))
);

CREATE INDEX idx_audit_log_occurred ON audit_log (occurred_at);
CREATE INDEX idx_audit_log_entity ON audit_log (entity_type, entity_id);
