-- Segunda instancia conoce las cuatro materias del órgano judicial (DFR: civil, familiar, mercantil y penal).
ALTER TABLE salas MODIFY materia ENUM('CIV','FAM','MER','PEN') NOT NULL;
ALTER TABLE tocas MODIFY materia ENUM('CIV','FAM','MER','PEN') NOT NULL;
