-- Oficialía lets its subject-matter names reach 60 characters; the case that arrives from an admitted
-- case file, the desks and the lawyers must hold the same name, so these columns grow to match.
-- (Taken from #220, which numbered it V003 before the integration migrations.)
ALTER TABLE cases MODIFY matter VARCHAR(60) NOT NULL;
ALTER TABLE desks MODIFY matter VARCHAR(60) NOT NULL;
ALTER TABLE users MODIFY matter VARCHAR(60) NULL;
