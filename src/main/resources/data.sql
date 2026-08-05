INSERT INTO faculty (id, name, acronym, active)
VALUES (1, 'Ingeniería en Tecnologías de la Información e Innovación Digital', 'TIID', TRUE),
       (2, 'Ingeniería en Biotecnología', 'BT', TRUE),
       (3, 'Ingeniería Mecatrónica', 'MEC', TRUE),
       (4, 'Ingeniería Biomédica', 'BIOM', TRUE),
       (5, 'Ingeniería en Logística', 'LOG', TRUE),
       (6, 'Ingeniería en Animación y Efectos Visuales', 'AEV', TRUE),
       (7, 'Ingeniería en Nanotecnología', 'NANO', TRUE),
       (8, 'Ingeniería en Energía y Desarrollo Sostenible', 'EDS', TRUE),
       (9, 'Ingeniería Ambiental y Sustentabilidad', 'AS', TRUE),
       (10, 'Licenciatura en Terapia Física', 'TF', TRUE),
       (11, 'Licenciatura en Administración', 'A', TRUE);

INSERT INTO student_group (faculty_id, section_number, term_number, label)
SELECT f.id,
       sections.section_number,
       terms.term_number,
       CONCAT(terms.term_number, '-', sections.section_number)
FROM faculty f
         CROSS JOIN (SELECT 1 AS section_number
                     UNION ALL
                     SELECT 2
                     UNION ALL
                     SELECT 3
                     UNION ALL
                     SELECT 4
                     UNION ALL
                     SELECT 5) sections
         CROSS JOIN (SELECT 1 AS term_number
                     UNION ALL
                     SELECT 2
                     UNION ALL
                     SELECT 3
                     UNION ALL
                     SELECT 4
                     UNION ALL
                     SELECT 5
                     UNION ALL
                     SELECT 6
                     UNION ALL
                     SELECT 7
                     UNION ALL
                     SELECT 8
                     UNION ALL
                     SELECT 9) terms;

INSERT INTO academic_period (id, year_value, code, name, start_date, end_date)
VALUES (1, 2026, 'JAN_APR', 'Enero - Abril 2026', '2026-01-07', '2026-04-30'),
       (2, 2026, 'MAY_AUG', 'Mayo - Agosto 2026', '2026-05-04', '2026-08-28'),
       (3, 2026, 'SEP_DEC', 'Septiembre - Diciembre 2026', '2026-09-02', '2026-12-19'),
       (4, 2027, 'JAN_APR', 'Enero - Abril 2027', '2027-01-07', '2027-04-30'),
       (5, 2027, 'MAY_AUG', 'Mayo - Agosto 2027', '2027-05-04', '2027-08-28'),
       (6, 2027, 'SEP_DEC', 'Septiembre - Diciembre 2027', '2027-09-02', '2027-12-19');

INSERT INTO app_user (id, full_name, email, password_hash, role)
VALUES (1, 'Eduardo Adán Sarabia Herrera', 'eduardo.sarabia@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'ADMIN'),
       (2, 'Joshua Contreras López', 'joshua.contreras@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'ADMIN'),
       (3, 'Luis Mario Rochín Angulo', 'luis.rochin@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'ADMIN'),
       (4, 'Carlos David Vera Arellano', 'carlos.vera@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'ADMIN'),
       (5, 'Gustavo Alonso Rendón Castillo', 'grendon@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (6, 'Daniel Omar Cuéllar Álvarez', 'dcuellar@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (7, 'Rosa Elena Mejía Castro', 'rmejia@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (8, 'Gloria Irene Téllez Rodríguez', 'gtellez@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (9, 'Lizette Peralta Partida', 'lperalta@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (10, 'Melissa Osuna Cárdenas', 'mosuna@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER'),
       (11, 'Patricia Guadalupe Torrero Martínez', 'ptorrero@upsin.edu.mx',
        '$2y$10$5nxIzJ6H/YvVF1QpScl.S./0gBoe9tVwa8ME9LR3G5lwYJCTYFIkG', 'TEACHER');

INSERT INTO admin_profile (user_id)
VALUES (1),
       (2),
       (3),
       (4);
INSERT INTO teacher_profile (user_id, academic_area, biography, contact)
VALUES (5, 'Matemáticas', 'Profesor con experiencia en matemáticas.', ''),
       (6, 'Informática', 'Especialista en programación.', ''),
       (7, 'Lenguas', 'Profesora de inglés.', ''),
       (8, 'Ambientes digitales', 'Especialista en diseño digital.', ''),
       (9, 'Ciencias Sociales', 'Profesora de formación humanista.', ''),
       (10, 'Programación', 'Especialista en desarrollo de software.', ''),
       (11, 'Ingeniería', 'Profesora de ingeniería.', '');

INSERT INTO subject (id, name, credits, description)
VALUES (1, 'Inglés I', 6, 'Desarrollo de habilidades del idioma inglés nivel I'),
       (2, 'Desarrollo Humano y Valores', 6, 'Formación en valores y desarrollo personal'),
       (3, 'Fundamentos Matemáticos', 8, 'Bases matemáticas para ingeniería'),
       (4, 'Fundamentos de Redes', 8, 'Introducción a redes de computadoras'),
       (5, 'Física', 8, 'Principios fundamentales de la física'),
       (6, 'Fundamentos de Programación', 8, 'Introducción a la lógica y programación'),
       (7, 'Comunicación y Habilidades Digitales', 6,
        'Comunicación efectiva y competencias digitales'),
       (8, 'Inglés II', 6, 'Desarrollo de habilidades del idioma inglés nivel II'),
       (9, 'Habilidades Socioemocionales y Manejo de Conflictos', 6,
        'Gestión emocional y resolución de conflictos'),
       (10, 'Cálculo Diferencial', 8, 'Fundamentos del cálculo diferencial'),
       (11, 'Conmutación y Enrutamiento de Redes', 8, 'Configuración de switches y routers'),
       (12, 'Probabilidad y Estadística', 8, 'Fundamentos de probabilidad y estadística'),
       (13, 'Programación Estructurada', 8, 'Programación estructurada'),
       (14, 'Sistemas Operativos', 8, 'Fundamentos y administración de sistemas operativos'),
       (15, 'Inglés III', 6, 'Desarrollo de habilidades del idioma inglés nivel III'),
       (16, 'Desarrollo del Pensamiento y Toma de Decisiones', 6,
        'Pensamiento crítico y toma de decisiones'),
       (17, 'Cálculo Integral', 8, 'Cálculo integral y aplicaciones'),
       (18, 'Tópicos de Calidad para el Diseño de Software', 8, 'Estándares y métricas de calidad'),
       (19, 'Bases de Datos', 8, 'Fundamentos de bases de datos relacionales'),
       (20, 'Programación Orientada a Objetos', 8, 'Paradigma orientado a objetos'),
       (21, 'Proyecto Integrador I', 6, 'Proyecto integrador primera etapa'),
       (22, 'Inglés IV', 6, 'Desarrollo de habilidades del idioma inglés nivel IV'),
       (23, 'Ética Profesional', 6, 'Principios éticos profesionales'),
       (24, 'Cálculo de Varias Variables', 8, 'Cálculo de varias variables'),
       (25, 'Aplicaciones Web', 8, 'Desarrollo de aplicaciones web'),
       (26, 'Estructura de Datos', 8, 'Organización y manejo de estructuras de datos'),
       (27, 'Desarrollo de Aplicaciones Móviles', 8, 'Diseño y desarrollo de apps móviles'),
       (28, 'Análisis y Diseño de Software', 8, 'Metodologías para análisis y diseño'),
       (29, 'Inglés V', 6, 'Desarrollo de habilidades del idioma inglés nivel V'),
       (30, 'Liderazgo de Equipos de Alto Desempeño', 6, 'Gestión de equipos'),
       (31, 'Ecuaciones Diferenciales', 8, 'Resolución de ecuaciones diferenciales'),
       (32, 'Aplicaciones Web Orientadas a Servicios', 8, 'Desarrollo de servicios web y APIs'),
       (33, 'Bases de Datos Avanzadas', 8, 'Técnicas avanzadas de bases de datos'),
       (34, 'Estándares y Métricas para el Desarrollo de Software', 8,
        'Métricas del ciclo de vida'),
       (35, 'Proyecto Integrador II', 6, 'Proyecto integrador segunda etapa'),
       (36, 'Inglés VI', 6, 'Desarrollo de habilidades del idioma inglés nivel VI'),
       (37, 'Habilidades Gerenciales', 6, 'Competencias para gestión empresarial'),
       (38, 'Formulación de Proyectos de Tecnología', 8, 'Formulación de proyectos'),
       (39, 'Fundamentos de Inteligencia Artificial', 8, 'Introducción a inteligencia artificial'),
       (40, 'Ética y Legislación en Tecnologías de la Información', 6, 'Marco legal y ético de TI'),
       (41, 'Optativa I', 6, 'Materia optativa primer bloque'),
       (42, 'Seguridad Informática', 8, 'Fundamentos de ciberseguridad'),
       (43, 'Inglés VII', 6, 'Desarrollo de habilidades del idioma inglés nivel VII'),
       (44, 'Electrónica Digital', 8, 'Electrónica digital aplicada'),
       (45, 'Gestión de Proyectos de Tecnología', 8, 'Administración de proyectos'),
       (46, 'Programación para Inteligencia Artificial', 8, 'Soluciones con IA'),
       (47, 'Administración de Servidores', 8, 'Gestión de servidores'),
       (48, 'Optativa II', 6, 'Materia optativa segundo bloque'),
       (49, 'Informática Forense', 8, 'Análisis forense digital'),
       (50, 'Inglés VIII', 6, 'Desarrollo de habilidades del idioma inglés nivel VIII'),
       (51, 'Internet de las Cosas', 8, 'Fundamentos y aplicaciones de IoT'),
       (52, 'Evaluación de Proyectos de Tecnología', 8, 'Evaluación de proyectos'),
       (53, 'Ciencia de Datos', 8, 'Análisis y procesamiento de datos'),
       (54, 'Tecnologías Disruptivas', 8, 'Tecnologías emergentes'),
       (55, 'Optativa III', 6, 'Materia optativa tercer bloque'),
       (56, 'Proyecto Integrador III', 6, 'Proyecto integrador tercera etapa');

INSERT INTO app_setting (setting_key, setting_value)
VALUES ('student_self_registration_enabled', 'true');
