-- Localizes the user-facing names of existing academic periods.
-- Period codes, dates, IDs, and foreign-key relationships stay unchanged.
START TRANSACTION;

UPDATE academic_period
SET name = CASE code
               WHEN 'JAN_APR' THEN CONCAT('Enero - Abril ', year_value)
               WHEN 'MAY_AUG' THEN CONCAT('Mayo - Agosto ', year_value)
               WHEN 'SEP_DEC' THEN CONCAT('Septiembre - Diciembre ', year_value)
               ELSE name
    END
WHERE id > 0
  AND code IN ('JAN_APR', 'MAY_AUG', 'SEP_DEC');

COMMIT;
