CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  role VARCHAR(10) NOT NULL,
  expert_id BIGINT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_users_expert FOREIGN KEY (expert_id) REFERENCES experts (id),
  CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'EXPERT')),
  CONSTRAINT ck_users_expert CHECK ((role = 'EXPERT') = (expert_id IS NOT NULL))
);
