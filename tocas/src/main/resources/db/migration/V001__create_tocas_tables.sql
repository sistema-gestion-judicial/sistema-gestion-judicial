-- Base sgj_tocas (MySQL 8.4). Segunda Instancia / Apelaciones.
CREATE TABLE IF NOT EXISTS users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(150) NOT NULL,
  full_name VARCHAR(150) NOT NULL,
  role ENUM('MAGISTRADO','ADMIN_TOCAS','ADMINISTRADOR') NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  salt VARCHAR(100) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_users_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS salas (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(120) NOT NULL,
  ubicacion VARCHAR(200) NULL,
  materia ENUM('CIV','FAM') NOT NULL,
  magistrado_titular_id INT NULL,
  estado ENUM('DISPONIBLE','OCUPADA') NOT NULL DEFAULT 'DISPONIBLE',
  fecha_libre DATE NULL,
  UNIQUE KEY uq_salas_nombre (nombre),
  CONSTRAINT fk_salas_titular FOREIGN KEY (magistrado_titular_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS tocas (
  id INT AUTO_INCREMENT PRIMARY KEY,
  folio VARCHAR(20) NOT NULL,
  folio_num INT NOT NULL,
  folio_anio INT NOT NULL,
  expediente_origen VARCHAR(20) NOT NULL,
  materia ENUM('CIV','FAM') NOT NULL,
  juzgado_origen VARCHAR(150) NOT NULL,
  actor VARCHAR(200) NOT NULL,
  demandado VARCHAR(200) NOT NULL,
  sala_id INT NOT NULL,
  magistrado_id INT NULL,
  estado ENUM('NUEVA','PROXIMA','CONCLUIDA') NOT NULL DEFAULT 'NUEVA',
  fecha_recepcion DATE NOT NULL,
  fecha_conclusion DATE NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_tocas_folio (folio),
  UNIQUE KEY uq_tocas_folio_num (folio_anio, folio_num),
  UNIQUE KEY uq_tocas_expediente (expediente_origen),
  CONSTRAINT fk_tocas_sala FOREIGN KEY (sala_id) REFERENCES salas (id),
  CONSTRAINT fk_tocas_magistrado FOREIGN KEY (magistrado_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS toca_documents (
  id INT AUTO_INCREMENT PRIMARY KEY,
  toca_id INT NOT NULL,
  instancia ENUM('PRIMERA_INSTANCIA','SEGUNDA_INSTANCIA') NOT NULL,
  titulo VARCHAR(200) NOT NULL,
  paginas INT NOT NULL DEFAULT 0,
  url_pdf VARCHAR(500) NULL,
  fecha DATE NULL,
  CONSTRAINT fk_docs_toca FOREIGN KEY (toca_id) REFERENCES tocas (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ponencias (
  id INT AUTO_INCREMENT PRIMARY KEY,
  toca_id INT NOT NULL,
  magistrado_id INT NOT NULL,
  fecha_ponencia DATE NULL,
  anotacion TEXT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_ponencias_toca FOREIGN KEY (toca_id) REFERENCES tocas (id) ON DELETE CASCADE,
  CONSTRAINT fk_ponencias_magistrado FOREIGN KEY (magistrado_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS resolutions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  toca_id INT NOT NULL,
  resultando MEDIUMTEXT NOT NULL,
  considerando MEDIUMTEXT NOT NULL,
  puntos_resolutivos MEDIUMTEXT NOT NULL,
  estado ENUM('BORRADOR','FINALIZADA') NOT NULL DEFAULT 'BORRADOR',
  fecha_guardado DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_resolutions_toca (toca_id),
  CONSTRAINT fk_resolutions_toca FOREIGN KEY (toca_id) REFERENCES tocas (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS visual_config (
  id TINYINT PRIMARY KEY,
  logo_url VARCHAR(500) NULL,
  color_principal CHAR(7) NOT NULL,
  color_secundario CHAR(7) NOT NULL,
  color_fondo CHAR(7) NOT NULL,
  color_nueva CHAR(7) NOT NULL,
  color_proxima CHAR(7) NOT NULL,
  color_concluida CHAR(7) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS audit_log (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NULL,
  accion VARCHAR(60) NOT NULL,
  entidad VARCHAR(60) NOT NULL,
  detalle TEXT NULL,
  fecha_hora DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_audit_fecha (fecha_hora),
  CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO visual_config (id, logo_url, color_principal, color_secundario, color_fondo, color_nueva, color_proxima, color_concluida)
VALUES (1, '/assets/shared/img/logo-scales.svg', '#8A1538', '#B38E5D', '#F5F5F5', '#1E88E5', '#F9A825', '#2E7D32');
