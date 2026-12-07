-- The court each user works in (the JJ of DE-AAAA-JJ-NNNNN, the code of Oficialía's catalog). The administrator
-- of Audiencias is registered by the administrator of the judicial body for one court, and the lawyers that
-- administrator registers belong to the same court.
ALTER TABLE users ADD COLUMN court_code CHAR(2) NULL AFTER matter;
