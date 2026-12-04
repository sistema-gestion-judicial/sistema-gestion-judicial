CREATE TABLE expert_documents (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  expert_id BIGINT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  size_bytes INT NOT NULL,
  stored_path VARCHAR(500) NOT NULL,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_expert_documents_expert FOREIGN KEY (expert_id) REFERENCES experts (id) ON DELETE CASCADE
);

CREATE INDEX idx_expert_documents_expert ON expert_documents (expert_id);
