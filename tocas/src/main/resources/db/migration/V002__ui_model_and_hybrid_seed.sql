-- V002: tablas que necesita la interfaz de Magistrado (ponencias, bitacora, avisos) y estado de la siembra hibrida.
ALTER TABLE users ADD COLUMN username VARCHAR(60) NULL, ADD COLUMN role_title VARCHAR(100) NULL;

ALTER TABLE resolutions
  ADD COLUMN res_version INT NOT NULL DEFAULT 1,
  ADD COLUMN started_date DATE NULL,
  ADD COLUMN finalized_at DATETIME NULL,
  ADD COLUMN pages INT NOT NULL DEFAULT 1,
  ADD COLUMN signed_file_name VARCHAR(255) NULL,
  ADD COLUMN signed_pages INT NOT NULL DEFAULT 0,
  ADD COLUMN signed_size BIGINT NOT NULL DEFAULT 0,
  ADD COLUMN signed_uploaded_at DATETIME NULL,
  ADD COLUMN signed_path VARCHAR(500) NULL;

CREATE TABLE IF NOT EXISTS hearings (
  id INT AUTO_INCREMENT PRIMARY KEY,
  toca_id INT NOT NULL,
  judge_id INT NOT NULL,
  hearing_date DATE NOT NULL,
  hearing_time TIME NOT NULL,
  hearing_type VARCHAR(20) NOT NULL,
  hearing_status VARCHAR(20) NOT NULL DEFAULT 'UPCOMING',
  judge_name VARCHAR(150) NULL,
  room_name VARCHAR(120) NULL,
  auto_assigned BOOLEAN NOT NULL DEFAULT FALSE,
  started_at DATETIME NULL,
  finished_at DATETIME NULL,
  KEY idx_hearings_toca (toca_id),
  KEY idx_hearings_judge (judge_id, hearing_date),
  CONSTRAINT fk_hearings_toca FOREIGN KEY (toca_id) REFERENCES tocas (id) ON DELETE CASCADE,
  CONSTRAINT fk_hearings_judge FOREIGN KEY (judge_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS hearing_entries (
  id INT AUTO_INCREMENT PRIMARY KEY,
  hearing_id INT NOT NULL,
  entry_ts DATETIME NOT NULL,
  entry_type VARCHAR(20) NOT NULL,
  entry_text TEXT NOT NULL,
  edited BOOLEAN NOT NULL DEFAULT FALSE,
  KEY idx_entries_hearing (hearing_id, entry_ts),
  CONSTRAINT fk_entries_hearing FOREIGN KEY (hearing_id) REFERENCES hearings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS appeal_audit (
  id INT AUTO_INCREMENT PRIMARY KEY,
  toca_id INT NOT NULL,
  occurred_at DATETIME NOT NULL,
  username VARCHAR(100) NOT NULL,
  accion VARCHAR(100) NOT NULL,
  detalle TEXT NULL,
  KEY idx_appeal_audit_toca (toca_id, occurred_at),
  CONSTRAINT fk_appeal_audit_toca FOREIGN KEY (toca_id) REFERENCES tocas (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS notifications (
  id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  toca_id INT NULL,
  notif_type VARCHAR(30) NOT NULL,
  title VARCHAR(200) NOT NULL,
  message TEXT NOT NULL,
  created_at DATETIME NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  KEY idx_notifications_user (user_id, created_at),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tocas_seed_state (
  id TINYINT NOT NULL PRIMARY KEY,
  seed_version VARCHAR(60) NOT NULL,
  applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
