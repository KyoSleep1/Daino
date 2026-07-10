INSERT INTO faculty (id, name, acronym, active) VALUES
    (1, 'Ingenieria en Tecnologias de la Informacion e Innovacion Digital', 'TIID', TRUE),
    (2, 'Ingenieria en Biotecnologia', 'BT', TRUE),
    (3, 'Ingenieria Mecatronica', 'MEC', TRUE),
    (4, 'Ingenieria Biomedica', 'BIOM', TRUE),
    (5, 'Ingenieria en Logistica', 'LOG', TRUE),
    (6, 'Ingenieria en Animacion y Efectos Visuales', 'AEV', TRUE),
    (7, 'Ingenieria en Nanotecnologia', 'NANO', TRUE),
    (8, 'Ingenieria en Energia y Desarrollo Sostenible', 'EDS', TRUE),
    (9, 'Ingenieria Ambiental y Sustentabilidad', 'AS', TRUE),
    (10, 'Licenciatura en Terapia Fisica', 'TF', TRUE),
    (11, 'Licenciatura en Administracion', 'A', TRUE);

INSERT INTO student_group (faculty_id, section_number, term_number, label)
SELECT f.id, sections.section_number, terms.term_number,
       CONCAT(sections.section_number, '-', terms.term_number)
FROM faculty f
CROSS JOIN (SELECT 1 AS section_number UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5) sections
CROSS JOIN (SELECT 1 AS term_number UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9) terms;

INSERT INTO academic_period (id, year_value, code, name, start_date, end_date) VALUES
    (1, 2026, 'JAN_APR', 'January - April 2026', '2026-01-07', '2026-04-30'),
    (2, 2026, 'MAY_AUG', 'May - August 2026', '2026-05-04', '2026-08-28'),
    (3, 2026, 'SEP_DEC', 'September - December 2026', '2026-09-02', '2026-12-19'),
    (4, 2027, 'JAN_APR', 'January - April 2027', '2027-01-07', '2027-04-30'),
    (5, 2027, 'MAY_AUG', 'May - August 2027', '2027-05-04', '2027-08-28'),
    (6, 2027, 'SEP_DEC', 'September - December 2027', '2027-09-02', '2027-12-19');

INSERT INTO app_user (id, full_name, email, password_hash, role) VALUES
    (1, 'Eduardo Adan Sarabia Herrera', 'eduardo.sarabia@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'admin'),
    (2, 'Joshua Contreras Lopez', 'joshua.contreras@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'admin'),
    (3, 'Luis Mario Rochin Angulo', 'luis.rochin@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'admin'),
    (4, 'Carlos David Vera Arellano', 'carlos.vera@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'admin'),
    (5, 'Gustavo Alonso Rendon Castillo', 'grendon@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (6, 'Daniel Omar Cuellar Alvarez', 'dcuellar@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (7, 'Rosa Elena Mejia Castro', 'rmejia@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (8, 'Gloria Irene Tellez Rodriguez', 'gtellez@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (9, 'Lizette Peralta Partida', 'lperalta@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (10, 'Melissa Osuna Cardenas', 'mosuna@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher'),
    (11, 'Patricia Guadalupe Torrero Martinez', 'ptorrero@upsin.edu.mx', '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'teacher');

INSERT INTO admin_profile (user_id) VALUES (1), (2), (3), (4);
INSERT INTO teacher_profile (user_id, academic_area, biography, contact) VALUES
    (5, 'Matematicas', 'Profesor con experiencia en matematicas.', ''), (6, 'Informatica', 'Especialista en programacion.', ''),
    (7, 'Lenguas', 'Profesora de ingles.', ''), (8, 'Ambientes digitales', 'Especialista en diseno digital.', ''),
    (9, 'Ciencias Sociales', 'Profesora de formacion humanista.', ''), (10, 'Programacion', 'Especialista en desarrollo de software.', ''),
    (11, 'Ingenieria', 'Profesora de ingenieria.', '');

INSERT INTO subject (id, name, credits, description) VALUES
    (1, 'Ingles I', 6, 'Desarrollo de habilidades del idioma ingles nivel I'), (2, 'Desarrollo Humano Y Valores', 6, 'Formacion en valores y desarrollo personal'), (3, 'Fundamentos Matematicos', 8, 'Bases matematicas para ingenieria'), (4, 'Fundamentos De Redes', 8, 'Introduccion a redes de computadoras'), (5, 'Fisica', 8, 'Principios fundamentales de la fisica'), (6, 'Fundamentos De Programacion', 8, 'Introduccion a la logica y programacion'), (7, 'Comunicacion Y Habilidades Digitales', 6, 'Comunicacion efectiva y competencias digitales'),
    (8, 'Ingles II', 6, 'Desarrollo de habilidades del idioma ingles nivel II'), (9, 'Habilidades Socioemocionales Y Manejo De Conflictos', 6, 'Gestion emocional y resolucion de conflictos'), (10, 'Calculo Diferencial', 8, 'Fundamentos del calculo diferencial'), (11, 'Conmutacion Y Enrutamiento De Redes', 8, 'Configuracion de switches y routers'), (12, 'Probabilidad Y Estadistica', 8, 'Fundamentos de probabilidad y estadistica'), (13, 'Programacion Estructurada', 8, 'Programacion estructurada'), (14, 'Sistemas Operativos', 8, 'Fundamentos y administracion de sistemas operativos'),
    (15, 'Ingles III', 6, 'Desarrollo de habilidades del idioma ingles nivel III'), (16, 'Desarrollo Del Pensamiento Y Toma De Decisiones', 6, 'Pensamiento critico y toma de decisiones'), (17, 'Calculo Integral', 8, 'Calculo integral y aplicaciones'), (18, 'Topicos De Calidad Para El Diseno De Software', 8, 'Estandares y metricas de calidad'), (19, 'Bases De Datos', 8, 'Fundamentos de bases de datos relacionales'), (20, 'Programacion Orientada A Objetos', 8, 'Paradigma orientado a objetos'), (21, 'Proyecto Integrador I', 6, 'Proyecto integrador primera etapa'),
    (22, 'Ingles IV', 6, 'Desarrollo de habilidades del idioma ingles nivel IV'), (23, 'Etica Profesional', 6, 'Principios eticos profesionales'), (24, 'Calculo De Varias Variables', 8, 'Calculo de varias variables'), (25, 'Aplicaciones Web', 8, 'Desarrollo de aplicaciones web'), (26, 'Estructura De Datos', 8, 'Organizacion y manejo de estructuras de datos'), (27, 'Desarrollo De Aplicaciones Moviles', 8, 'Diseno y desarrollo de apps moviles'), (28, 'Analisis Y Diseno De Software', 8, 'Metodologias para analisis y diseno'),
    (29, 'Ingles V', 6, 'Desarrollo de habilidades del idioma ingles nivel V'), (30, 'Liderazgo De Equipos De Alto Desempeno', 6, 'Gestion de equipos'), (31, 'Ecuaciones Diferenciales', 8, 'Resolucion de ecuaciones diferenciales'), (32, 'Aplicaciones Web Orientadas A Servicios', 8, 'Desarrollo de servicios web y APIs'), (33, 'Bases De Datos Avanzadas', 8, 'Tecnicas avanzadas de bases de datos'), (34, 'Estandares Y Metricas Para El Desarrollo De Software', 8, 'Metricas del ciclo de vida'), (35, 'Proyecto Integrador II', 6, 'Proyecto integrador segunda etapa'),
    (36, 'Ingles VI', 6, 'Desarrollo de habilidades del idioma ingles nivel VI'), (37, 'Habilidades Gerenciales', 6, 'Competencias para gestion empresarial'), (38, 'Formulacion De Proyectos De Tecnologia', 8, 'Formulacion de proyectos'), (39, 'Fundamentos De Inteligencia Artificial', 8, 'Introduccion a inteligencia artificial'), (40, 'Etica Y Legislacion En Tecnologias De La Informacion', 6, 'Marco legal y etico de TI'), (41, 'Optativa I', 6, 'Materia optativa primer bloque'), (42, 'Seguridad Informatica', 8, 'Fundamentos de ciberseguridad'),
    (43, 'Ingles VII', 6, 'Desarrollo de habilidades del idioma ingles nivel VII'), (44, 'Electronica Digital', 8, 'Electronica digital aplicada'), (45, 'Gestion De Proyectos De Tecnologia', 8, 'Administracion de proyectos'), (46, 'Programacion Para Inteligencia Artificial', 8, 'Soluciones con IA'), (47, 'Administracion De Servidores', 8, 'Gestion de servidores'), (48, 'Optativa II', 6, 'Materia optativa segundo bloque'), (49, 'Informatica Forense', 8, 'Analisis forense digital'),
    (50, 'Ingles VIII', 6, 'Desarrollo de habilidades del idioma ingles nivel VIII'), (51, 'Internet De Las Cosas', 8, 'Fundamentos y aplicaciones de IoT'), (52, 'Evaluacion De Proyectos De Tecnologia', 8, 'Evaluacion de proyectos'), (53, 'Ciencia De Datos', 8, 'Analisis y procesamiento de datos'), (54, 'Tecnologias Disruptivas', 8, 'Tecnologias emergentes'), (55, 'Optativa III', 6, 'Materia optativa tercer bloque'), (56, 'Proyecto Integrador III', 6, 'Proyecto integrador tercera etapa');

INSERT INTO app_setting (setting_key, setting_value) VALUES ('student_self_registration_enabled', 'true');
