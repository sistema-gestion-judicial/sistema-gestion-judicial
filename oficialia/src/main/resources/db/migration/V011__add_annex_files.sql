-- Where the PDF of each annex is kept, relative to OFICIALIA_UPLOAD_DIR (DFR 3.3). Annexes saved before this
-- column only have their name and size, so it stays empty for them.
ALTER TABLE annexes ADD COLUMN stored_path VARCHAR(500) NULL;
