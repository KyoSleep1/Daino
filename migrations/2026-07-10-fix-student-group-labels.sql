START TRANSACTION;

UPDATE student_group
SET label = CONCAT('TMP-', id)
WHERE id > 0;

UPDATE student_group
SET label = CONCAT(term_number, '-', section_number)
WHERE id > 0;

COMMIT;
