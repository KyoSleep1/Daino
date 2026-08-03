-- Adds Spanish accents and natural capitalization to seeded academic catalog data.
-- IDs and foreign-key relationships stay unchanged.
-- `WHERE id IN (...)` keeps MySQL safe-update mode happy in MySQL Workbench.
START TRANSACTION;

UPDATE faculty
SET name = CASE id
               WHEN 1 THEN 'Ingeniería en Tecnologías de la Información e Innovación Digital'
               WHEN 2 THEN 'Ingeniería en Biotecnología'
               WHEN 3 THEN 'Ingeniería Mecatrónica'
               WHEN 4 THEN 'Ingeniería Biomédica'
               WHEN 5 THEN 'Ingeniería en Logística'
               WHEN 6 THEN 'Ingeniería en Animación y Efectos Visuales'
               WHEN 7 THEN 'Ingeniería en Nanotecnología'
               WHEN 8 THEN 'Ingeniería en Energía y Desarrollo Sostenible'
               WHEN 9 THEN 'Ingeniería Ambiental y Sustentabilidad'
               WHEN 10 THEN 'Licenciatura en Terapia Física'
               WHEN 11 THEN 'Licenciatura en Administración'
               ELSE name
    END
WHERE id IN (1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);

UPDATE app_user
SET full_name = CASE id
                    WHEN 1 THEN 'Eduardo Adán Sarabia Herrera'
                    WHEN 2 THEN 'Joshua Contreras López'
                    WHEN 3 THEN 'Luis Mario Rochín Angulo'
                    WHEN 4 THEN 'Carlos David Vera Arellano'
                    WHEN 5 THEN 'Gustavo Alonso Rendón Castillo'
                    WHEN 6 THEN 'Daniel Omar Cuéllar Álvarez'
                    WHEN 7 THEN 'Rosa Elena Mejía Castro'
                    WHEN 8 THEN 'Gloria Irene Téllez Rodríguez'
                    WHEN 9 THEN 'Lizette Peralta Partida'
                    WHEN 10 THEN 'Melissa Osuna Cárdenas'
                    WHEN 11 THEN 'Patricia Guadalupe Torrero Martínez'
                    ELSE full_name
    END
WHERE id IN (1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);

UPDATE teacher_profile
SET academic_area = CASE user_id
                        WHEN 5 THEN 'Matemáticas'
                        WHEN 6 THEN 'Informática'
                        WHEN 7 THEN 'Lenguas'
                        WHEN 8 THEN 'Ambientes digitales'
                        WHEN 9 THEN 'Ciencias Sociales'
                        WHEN 10 THEN 'Programación'
                        WHEN 11 THEN 'Ingeniería'
                        ELSE academic_area
    END,
    biography     = CASE user_id
                        WHEN 5 THEN 'Profesor con experiencia en matemáticas.'
                        WHEN 6 THEN 'Especialista en programación.'
                        WHEN 7 THEN 'Profesora de inglés.'
                        WHEN 8 THEN 'Especialista en diseño digital.'
                        WHEN 9 THEN 'Profesora de formación humanista.'
                        WHEN 10 THEN 'Especialista en desarrollo de software.'
                        WHEN 11 THEN 'Profesora de ingeniería.'
                        ELSE biography
        END
WHERE user_id IN (5, 6, 7, 8, 9, 10, 11);

UPDATE subject
SET name        = CASE id
                      WHEN 1 THEN 'Inglés I'
                      WHEN 2 THEN 'Desarrollo Humano y Valores'
                      WHEN 3 THEN 'Fundamentos Matemáticos'
                      WHEN 4 THEN 'Fundamentos de Redes'
                      WHEN 5 THEN 'Física'
                      WHEN 6 THEN 'Fundamentos de Programación'
                      WHEN 7 THEN 'Comunicación y Habilidades Digitales'
                      WHEN 8 THEN 'Inglés II'
                      WHEN 9 THEN 'Habilidades Socioemocionales y Manejo de Conflictos'
                      WHEN 10 THEN 'Cálculo Diferencial'
                      WHEN 11 THEN 'Conmutación y Enrutamiento de Redes'
                      WHEN 12 THEN 'Probabilidad y Estadística'
                      WHEN 13 THEN 'Programación Estructurada'
                      WHEN 14 THEN 'Sistemas Operativos'
                      WHEN 15 THEN 'Inglés III'
                      WHEN 16 THEN 'Desarrollo del Pensamiento y Toma de Decisiones'
                      WHEN 17 THEN 'Cálculo Integral'
                      WHEN 18 THEN 'Tópicos de Calidad para el Diseño de Software'
                      WHEN 19 THEN 'Bases de Datos'
                      WHEN 20 THEN 'Programación Orientada a Objetos'
                      WHEN 21 THEN 'Proyecto Integrador I'
                      WHEN 22 THEN 'Inglés IV'
                      WHEN 23 THEN 'Ética Profesional'
                      WHEN 24 THEN 'Cálculo de Varias Variables'
                      WHEN 25 THEN 'Aplicaciones Web'
                      WHEN 26 THEN 'Estructura de Datos'
                      WHEN 27 THEN 'Desarrollo de Aplicaciones Móviles'
                      WHEN 28 THEN 'Análisis y Diseño de Software'
                      WHEN 29 THEN 'Inglés V'
                      WHEN 30 THEN 'Liderazgo de Equipos de Alto Desempeño'
                      WHEN 31 THEN 'Ecuaciones Diferenciales'
                      WHEN 32 THEN 'Aplicaciones Web Orientadas a Servicios'
                      WHEN 33 THEN 'Bases de Datos Avanzadas'
                      WHEN 34 THEN 'Estándares y Métricas para el Desarrollo de Software'
                      WHEN 35 THEN 'Proyecto Integrador II'
                      WHEN 36 THEN 'Inglés VI'
                      WHEN 37 THEN 'Habilidades Gerenciales'
                      WHEN 38 THEN 'Formulación de Proyectos de Tecnología'
                      WHEN 39 THEN 'Fundamentos de Inteligencia Artificial'
                      WHEN 40 THEN 'Ética y Legislación en Tecnologías de la Información'
                      WHEN 41 THEN 'Optativa I'
                      WHEN 42 THEN 'Seguridad Informática'
                      WHEN 43 THEN 'Inglés VII'
                      WHEN 44 THEN 'Electrónica Digital'
                      WHEN 45 THEN 'Gestión de Proyectos de Tecnología'
                      WHEN 46 THEN 'Programación para Inteligencia Artificial'
                      WHEN 47 THEN 'Administración de Servidores'
                      WHEN 48 THEN 'Optativa II'
                      WHEN 49 THEN 'Informática Forense'
                      WHEN 50 THEN 'Inglés VIII'
                      WHEN 51 THEN 'Internet de las Cosas'
                      WHEN 52 THEN 'Evaluación de Proyectos de Tecnología'
                      WHEN 53 THEN 'Ciencia de Datos'
                      WHEN 54 THEN 'Tecnologías Disruptivas'
                      WHEN 55 THEN 'Optativa III'
                      WHEN 56 THEN 'Proyecto Integrador III'
                      ELSE name
    END,
    description = CASE id
                      WHEN 1 THEN 'Desarrollo de habilidades del idioma inglés nivel I'
                      WHEN 2 THEN 'Formación en valores y desarrollo personal'
                      WHEN 3 THEN 'Bases matemáticas para ingeniería'
                      WHEN 4 THEN 'Introducción a redes de computadoras'
                      WHEN 5 THEN 'Principios fundamentales de la física'
                      WHEN 6 THEN 'Introducción a la lógica y programación'
                      WHEN 7 THEN 'Comunicación efectiva y competencias digitales'
                      WHEN 8 THEN 'Desarrollo de habilidades del idioma inglés nivel II'
                      WHEN 9 THEN 'Gestión emocional y resolución de conflictos'
                      WHEN 10 THEN 'Fundamentos del cálculo diferencial'
                      WHEN 11 THEN 'Configuración de switches y routers'
                      WHEN 12 THEN 'Fundamentos de probabilidad y estadística'
                      WHEN 13 THEN 'Programación estructurada'
                      WHEN 14 THEN 'Fundamentos y administración de sistemas operativos'
                      WHEN 15 THEN 'Desarrollo de habilidades del idioma inglés nivel III'
                      WHEN 16 THEN 'Pensamiento crítico y toma de decisiones'
                      WHEN 17 THEN 'Cálculo integral y aplicaciones'
                      WHEN 18 THEN 'Estándares y métricas de calidad'
                      WHEN 19 THEN 'Fundamentos de bases de datos relacionales'
                      WHEN 20 THEN 'Paradigma orientado a objetos'
                      WHEN 21 THEN 'Proyecto integrador primera etapa'
                      WHEN 22 THEN 'Desarrollo de habilidades del idioma inglés nivel IV'
                      WHEN 23 THEN 'Principios éticos profesionales'
                      WHEN 24 THEN 'Cálculo de varias variables'
                      WHEN 25 THEN 'Desarrollo de aplicaciones web'
                      WHEN 26 THEN 'Organización y manejo de estructuras de datos'
                      WHEN 27 THEN 'Diseño y desarrollo de apps móviles'
                      WHEN 28 THEN 'Metodologías para análisis y diseño'
                      WHEN 29 THEN 'Desarrollo de habilidades del idioma inglés nivel V'
                      WHEN 30 THEN 'Gestión de equipos'
                      WHEN 31 THEN 'Resolución de ecuaciones diferenciales'
                      WHEN 32 THEN 'Desarrollo de servicios web y APIs'
                      WHEN 33 THEN 'Técnicas avanzadas de bases de datos'
                      WHEN 34 THEN 'Métricas del ciclo de vida'
                      WHEN 35 THEN 'Proyecto integrador segunda etapa'
                      WHEN 36 THEN 'Desarrollo de habilidades del idioma inglés nivel VI'
                      WHEN 37 THEN 'Competencias para gestión empresarial'
                      WHEN 38 THEN 'Formulación de proyectos'
                      WHEN 39 THEN 'Introducción a inteligencia artificial'
                      WHEN 40 THEN 'Marco legal y ético de TI'
                      WHEN 41 THEN 'Materia optativa primer bloque'
                      WHEN 42 THEN 'Fundamentos de ciberseguridad'
                      WHEN 43 THEN 'Desarrollo de habilidades del idioma inglés nivel VII'
                      WHEN 44 THEN 'Electrónica digital aplicada'
                      WHEN 45 THEN 'Administración de proyectos'
                      WHEN 46 THEN 'Soluciones con IA'
                      WHEN 47 THEN 'Gestión de servidores'
                      WHEN 48 THEN 'Materia optativa segundo bloque'
                      WHEN 49 THEN 'Análisis forense digital'
                      WHEN 50 THEN 'Desarrollo de habilidades del idioma inglés nivel VIII'
                      WHEN 51 THEN 'Fundamentos y aplicaciones de IoT'
                      WHEN 52 THEN 'Evaluación de proyectos'
                      WHEN 53 THEN 'Análisis y procesamiento de datos'
                      WHEN 54 THEN 'Tecnologías emergentes'
                      WHEN 55 THEN 'Materia optativa tercer bloque'
                      WHEN 56 THEN 'Proyecto integrador tercera etapa'
                      ELSE description
        END
WHERE id IN (
             1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
             11, 12, 13, 14, 15, 16, 17, 18, 19, 20,
             21, 22, 23, 24, 25, 26, 27, 28, 29, 30,
             31, 32, 33, 34, 35, 36, 37, 38, 39, 40,
             41, 42, 43, 44, 45, 46, 47, 48, 49, 50,
             51, 52, 53, 54, 55, 56
    );

COMMIT;
