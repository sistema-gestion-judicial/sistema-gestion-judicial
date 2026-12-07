-- Folio and case file numbers as the judicial body writes them, both counted per court and year:
--   folio of the request (registered, not yet ruled): OF-AAAA-JJ-NNNNN
--   case file (once the request is admissible):        DE-AAAA-JJ-NNNNN
-- Numbers already given (S-NNNNNN/AAAA and AAAA/NNNNN/JJ) are rewritten with the same year, court and number,
-- so they stay unique and every link between tables keeps pointing to the same request.

SET FOREIGN_KEY_CHECKS = 0;

-- Children first: they find their request by the old folio
UPDATE parties p JOIN demand_requests d ON d.folio = p.folio
  SET p.folio = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                       LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE annexes a JOIN demand_requests d ON d.folio = a.folio
  SET a.folio = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                       LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE duplicity_warning_decisions w JOIN demand_requests d ON d.folio = w.folio
  SET w.folio = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                       LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE request_status_history h JOIN demand_requests d ON d.folio = h.folio
  SET h.folio = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                       LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE case_files c JOIN demand_requests d ON d.folio = c.folio
  SET c.folio = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                       LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE audit_log l JOIN demand_requests d ON d.folio = l.entity_id
  SET l.entity_id = CONCAT('OF-', SUBSTRING_INDEX(d.folio, '/', -1), '-', d.court_code, '-',
                           LPAD(CAST(SUBSTRING(d.folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE l.entity_type = 'DEMAND_REQUEST' AND d.folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

UPDATE demand_requests
  SET folio = CONCAT('OF-', SUBSTRING_INDEX(folio, '/', -1), '-', court_code, '-',
                     LPAD(CAST(SUBSTRING(folio, 3, 6) AS UNSIGNED), 5, '0'))
  WHERE folio REGEXP '^S-[0-9]{6}/[0-9]{4}$';

-- Case file numbers: AAAA/NNNNN/JJ -> DE-AAAA-JJ-NNNNN
UPDATE second_instance_transfers
  SET case_file_number = CONCAT('DE-', SUBSTRING_INDEX(case_file_number, '/', 1), '-',
                                SUBSTRING_INDEX(case_file_number, '/', -1), '-',
                                SUBSTRING_INDEX(SUBSTRING_INDEX(case_file_number, '/', 2), '/', -1))
  WHERE case_file_number REGEXP '^[0-9]{4}/[0-9]{5}/[0-9]{2}$';

UPDATE audit_log
  SET entity_id = CONCAT('DE-', SUBSTRING_INDEX(entity_id, '/', 1), '-', SUBSTRING_INDEX(entity_id, '/', -1), '-',
                         SUBSTRING_INDEX(SUBSTRING_INDEX(entity_id, '/', 2), '/', -1))
  WHERE entity_type = 'CASE_FILE' AND entity_id REGEXP '^[0-9]{4}/[0-9]{5}/[0-9]{2}$';

UPDATE case_files
  SET number = CONCAT('DE-', SUBSTRING_INDEX(number, '/', 1), '-', SUBSTRING_INDEX(number, '/', -1), '-',
                      SUBSTRING_INDEX(SUBSTRING_INDEX(number, '/', 2), '/', -1))
  WHERE number REGEXP '^[0-9]{4}/[0-9]{5}/[0-9]{2}$';

UPDATE demand_requests
  SET case_file_number = CONCAT('DE-', SUBSTRING_INDEX(case_file_number, '/', 1), '-',
                                SUBSTRING_INDEX(case_file_number, '/', -1), '-',
                                SUBSTRING_INDEX(SUBSTRING_INDEX(case_file_number, '/', 2), '/', -1))
  WHERE case_file_number REGEXP '^[0-9]{4}/[0-9]{5}/[0-9]{2}$';

SET FOREIGN_KEY_CHECKS = 1;

-- The folio counter is now per court and year, like the case file counter
DROP TABLE request_folio_sequences;

CREATE TABLE request_folio_sequences (
  court_code CHAR(2) NOT NULL,
  year SMALLINT UNSIGNED NOT NULL,
  last_sequence INT UNSIGNED NOT NULL,
  PRIMARY KEY (court_code, year),
  CONSTRAINT fk_request_folio_sequences_court FOREIGN KEY (court_code) REFERENCES courts (code)
);

INSERT INTO request_folio_sequences (court_code, year, last_sequence)
  SELECT court_code, CAST(SUBSTRING(folio, 4, 4) AS UNSIGNED), MAX(CAST(SUBSTRING(folio, 12, 5) AS UNSIGNED))
  FROM demand_requests WHERE folio REGEXP '^OF-[0-9]{4}-[0-9]{2}-[0-9]{5}$'
  GROUP BY court_code, CAST(SUBSTRING(folio, 4, 4) AS UNSIGNED);
