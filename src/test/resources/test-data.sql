INSERT INTO faculty (id, name, acronym)
VALUES (1, 'Ingenieria en Tecnologias de la Informacion e Innovacion Digital', 'TIID'),
       (2, 'Ingenieria en Biotecnologia', 'BT');
INSERT INTO student_group (id, faculty_id, section_number, term_number, label)
VALUES (1, 1, 1, 1, '1-1'),
       (2, 1, 1, 3, '3-1'),
       (3, 2, 1, 1, '1-1');
INSERT INTO student_group (faculty_id, section_number, term_number, label)
SELECT f.id,
       sections.section_number,
       terms.term_number,
       CONCAT(terms.term_number, '-', sections.section_number)
FROM faculty f
         CROSS JOIN (SELECT 1 AS section_number
                     UNION ALL SELECT 2
                     UNION ALL SELECT 3
                     UNION ALL SELECT 4
                     UNION ALL SELECT 5) sections
         CROSS JOIN (SELECT 1 AS term_number
                     UNION ALL SELECT 2
                     UNION ALL SELECT 3
                     UNION ALL SELECT 4
                     UNION ALL SELECT 5
                     UNION ALL SELECT 6
                     UNION ALL SELECT 7
                     UNION ALL SELECT 8
                     UNION ALL SELECT 9) terms
WHERE NOT EXISTS (SELECT 1
                  FROM student_group existing
                  WHERE existing.faculty_id = f.id
                    AND existing.section_number = sections.section_number
                    AND existing.term_number = terms.term_number);
INSERT INTO academic_period (id, year_value, code, name, start_date, end_date)
VALUES (1, 2026, 'MAY_AUG', 'Mayo - Agosto 2026', '2026-05-04', '2026-08-28');
INSERT INTO app_user (id, full_name, email, password_hash, role)
VALUES (1, 'Administrador Sistema Daino', 'admin@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'ADMIN'),
       (2, 'Luis Garcia Lopez', 'luis.garcia@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (3, 'Ana Perez Garcia', '2023500378@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'STUDENT');
INSERT INTO admin_profile (user_id)
VALUES (1);
INSERT INTO teacher_profile (user_id, academic_area)
VALUES (2, 'Tecnologia');
INSERT INTO student_profile (user_id, student_number, faculty_id, active_group_id)
VALUES (3, '2023500378', 1, 2);
INSERT INTO subject (id, name, code, credits, description)
VALUES (1, 'Bases De Datos', 'BDD-1', 8, 'Bases de datos');
INSERT INTO course_offering (id, faculty_id, student_group_id, academic_period_id, subject_id,
                             teacher_user_id)
VALUES (1, 1, 2, 1, 1, 2);
INSERT INTO app_setting (setting_key, setting_value)
VALUES ('student_self_registration_enabled', 'true');
