-- An account created or reset with a generated password (by the administrator, or by the administrator of the
-- judicial body from Oficialía) must choose its own at the first sign in.
ALTER TABLE users ADD COLUMN must_change_password TINYINT(1) NOT NULL DEFAULT 0 AFTER salt;
