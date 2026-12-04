-- Every sala belongs to a judicial district, with the same codes Oficialía uses (CVA, YAU, JOJ, CUA).
-- A case file goes to a sala of the district of its court and, when there is none, to the nearest one
-- (DFR 3.6). The salas already registered are in Cuernavaca, seat of the Tribunal Superior de Justicia.
ALTER TABLE salas ADD COLUMN distrito VARCHAR(10) NOT NULL DEFAULT 'CVA' AFTER ubicacion;

-- Road distance between the seats of the judicial districts, in km, in both directions
CREATE TABLE IF NOT EXISTS distancias_distritos (
  origen VARCHAR(10) NOT NULL,
  destino VARCHAR(10) NOT NULL,
  km SMALLINT UNSIGNED NOT NULL,
  PRIMARY KEY (origen, destino)
);

INSERT INTO distancias_distritos (origen, destino, km) VALUES
  ('CVA', 'YAU', 30), ('YAU', 'CVA', 30),
  ('CVA', 'JOJ', 45), ('JOJ', 'CVA', 45),
  ('CVA', 'CUA', 50), ('CUA', 'CVA', 50),
  ('YAU', 'CUA', 20), ('CUA', 'YAU', 20),
  ('YAU', 'JOJ', 45), ('JOJ', 'YAU', 45),
  ('JOJ', 'CUA', 65), ('CUA', 'JOJ', 65);
