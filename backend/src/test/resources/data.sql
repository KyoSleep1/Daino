INSERT INTO app_user(id_user, full_name, role, email, password, creation_date, active) VALUES
    (1, 'Ana Perez Garcia', 'student', 'ana.perez@upsin.edu.mx', 'Alumno123', CURRENT_DATE, TRUE),
    (2, 'Luis Garcia Lopez', 'teacher', 'luis.garcia@upsin.edu.mx', 'Profesor123', CURRENT_DATE, TRUE),
    (6, 'Administrador Sistema Daino', 'admin', 'admin@upsin.edu.mx', 'Admin123', CURRENT_DATE, TRUE);

INSERT INTO administrator(id_admin, full_name, email, id_user) VALUES (1, 'Administrador Sistema Daino', 'admin@upsin.edu.mx', 6);
INSERT INTO student(enrollment, full_name, email, group_name, career, semester, id_user) VALUES (2023500378, 'Ana Perez Garcia', 'ana.perez@upsin.edu.mx', '3-1', 'Ingeniería', '3to', 1);
INSERT INTO teacher(id_teacher, full_name, email, academic_area, biography, contact, profile_picture, id_user) VALUES (1, 'Luis Garcia Lopez', 'luis.garcia@upsin.edu.mx', 'Tecnologías', '', '', '', 2);
INSERT INTO subject(id_subject, subject_name, subject_code, description, career, semester, credits) VALUES
    (1, 'Inglés III', 'ING-III', 'Inglés', 'Ingeniería', '3to', 6),
    (9, 'Internet De Las Cosas', 'IOT', 'IoT', 'Ingeniería', '9to', 8);
INSERT INTO taught_subjects(id_taught, group_name, period, id_teacher, id_subject) VALUES
    (1, '3-1', CURRENT_DATE, 1, 1),
    (6, '9-1', CURRENT_DATE, 1, 9);
INSERT INTO student_subject(enrollment, id_subject) VALUES (2023500378, 1);
INSERT INTO calendar(id_event, title, description, start_date, end_date, event_type, location) VALUES (1, 'Evento', 'Evento de prueba', CURRENT_DATE, CURRENT_DATE, 'Evento', 'Aula');
INSERT INTO notification(id_noti, title, message, is_read, sent_at, noti_type, id_user, id_admin, id_event) VALUES (1, 'Aviso', 'Mensaje de prueba', 'No', CURRENT_DATE, 'system', 1, 1, 1);
