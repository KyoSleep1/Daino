-- Run once on existing databases created with labels in section-term order.
-- IDs and foreign-key relationships stay unchanged.
-- `WHERE id > 0` keeps MySQL safe-update mode happy in MySQL Workbench.
START TRANSACTION;

UPDATE student_group
SET label = CONCAT('TMP-', id)
WHERE id > 0;

UPDATE student_group
SET label = CONCAT(term_number, '-', section_number)
WHERE id > 0;

COMMIT;
