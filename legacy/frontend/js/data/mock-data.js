// ============================================================
// Daino - Mock data (prototype, no database connection)
// Institutional domain: @upsin.edu.mx
// Study plan by terms. Active cohorts: 3rd, 6th, and 9th terms.
// The 6th term is in internship placement, so it has no active subjects.
// ============================================================

const EMAIL_DOMAIN = 'upsin.edu.mx';

const CAREERS = [
  'Tecnologías de la Información e Innovación Digital',
  'Biotecnología',
  'Mecatrónica',
  'Energía y Desarrollo Sostenible',
  'Logística',
  'Biomédica',
  'Animación y Efectos Visuales',
  'Nanotecnología',
  'Terapia Física',
  'Administración',
];

const DB = {

  // Prototype note: passwords are stored as plain text only for demo purposes.
  // A real backend must never store passwords this way.
  users: [
    { id:1, name:'Ana Pérez', email:'ana.perez@upsin.edu.mx', password:'Alumno123', role:'student', studentNumber:'2023500378', career:'Tecnologías de la Información e Innovación Digital', term:3, active:true },
    { id:2, name:'Luis García', email:'luis.garcia@upsin.edu.mx', password:'Profesor123', role:'teacher', academy:'Ciencias Básicas', active:true },
    { id:3, name:'María López', email:'maria.lopez@upsin.edu.mx', password:'Profesor123', role:'teacher', academy:'Tecnologías de la Información', active:true },
    { id:4, name:'Carlos Hernández', email:'carlos.hernandez@upsin.edu.mx', password:'Profesor123', role:'teacher', academy:'Ciencias Básicas', active:false },
    { id:5, name:'Ana Torres', email:'ana.torres@upsin.edu.mx', password:'Profesor123', role:'teacher', academy:'Idiomas', active:true },
    { id:6, name:'Administrador Sistema', email:'admin@upsin.edu.mx', password:'Admin123', role:'admin', active:true },
    { id:7, name:'Juan Pérez', email:'juan.perez@upsin.edu.mx', password:'Alumno123', role:'student', studentNumber:'2023500221', career:'Tecnologías de la Información e Innovación Digital', term:9, active:true },
  ],

  // Faculties (managed from Settings)
  faculties: [
    { id:1, name:'Facultad de Ingeniería' },
    { id:2, name:'Facultad de Ciencias' },
  ],

  // General subject catalog. The key belongs to the subject itself,
  // not a specific group, and a subject can be taught across multiple groups
  // by different teachers.
  subjects: [
    { id:1,  name:'Inglés III', code:'ING-III', career:'Tecnologías de la Información e Innovación Digital', term:3, credits:6, description:'Desarrollo de habilidades comunicativas en inglés, nivel intermedio.' },
    { id:2,  name:'Desarrollo Del Pensamiento Y Toma De Decisiones', code:'DPTD', career:'Administración', term:3, credits:6, description:'Herramientas para el análisis crítico y la toma de decisiones efectivas.' },
    { id:3,  name:'Cálculo Integral', code:'CALC-INT', career:'Tecnologías de la Información e Innovación Digital', term:6, credits:8, description:'Técnicas de integración y sus aplicaciones en ingeniería.' },
    { id:4,  name:'Tópicos De Calidad Para El Diseño De Software', code:'TCDS', career:'Tecnologías de la Información e Innovación Digital', term:3, credits:7, description:'Estándares y modelos de calidad aplicados al ciclo de vida del software.' },
    { id:5,  name:'Bases De Datos', code:'BD', career:'Tecnologías de la Información e Innovación Digital', term:5, credits:8, description:'Diseño, normalización e implementación de bases de datos relacionales.' },
    { id:6,  name:'Programación Orientada A Objetos', code:'POO', career:'Tecnologías de la Información e Innovación Digital', term:6, credits:9, description:'Principios de POO: herencia, polimorfismo, encapsulamiento y abstracción.' },
    { id:7,  name:'Proyecto Integrador I', code:'PI-I', career:'Tecnologías de la Información e Innovación Digital', term:3, credits:6, description:'Proyecto aplicado que integra los conocimientos del primer bloque de la carrera.' },
    { id:8,  name:'Inglés VIII', code:'ING-VIII', career:'Administración', term:8, credits:6, description:'Inglés avanzado orientado a negocios y comunicación profesional.' },
    { id:9,  name:'Internet De Las Cosas', code:'IOT', career:'Tecnologías de la Información e Innovación Digital', term:9, credits:8, description:'Diseño e implementación de soluciones conectadas mediante sensores y redes.' },
    { id:10, name:'Evaluación De Proyectos De Tecnología', code:'EPT', career:'Tecnologías de la Información e Innovación Digital', term:7, credits:7, description:'Metodologías para evaluar la viabilidad técnica, económica y social de proyectos tecnológicos.' },
    { id:11, name:'Ciencia De Datos', code:'CD', career:'Tecnologías de la Información e Innovación Digital', term:6, credits:9, description:'Análisis exploratorio, modelado estadístico y visualización de datos.' },
    { id:12, name:'Tecnologías Disruptivas', code:'TD', career:'Nanotecnología', term:8, credits:6, description:'Panorama de tecnologías emergentes y su impacto en distintas industrias.' },
    { id:13, name:'Optativa III', code:'OPT-III', career:'Biotecnología', term:9, credits:5, description:'Materia optativa de especialización según el área de interés del estudiante.' },
    { id:14, name:'Proyecto Integrador III', code:'PI-III', career:'Tecnologías de la Información e Innovación Digital', term:9, credits:8, description:'Proyecto final que integra las competencias adquiridas a lo largo de la carrera.' },
  ],

  // Active groups this term: many-to-many relationship between subjects
  // and teachers. Groups exist only for active cohorts without internship
  // placement (3rd and 9th terms). The 6th term has no active groups.
  groups: [
    { id:1, subjectId:1, teacherId:5, group:'3-1', students:30 },               // Inglés III — Ana Torres
    { id:2, subjectId:2, teacherId:4, group:'3-1', students:28 },               // Desarrollo del Pensamiento — Carlos Hernández
    { id:3, subjectId:4, teacherId:2, group:'3-1', students:31 },               // Tópicos de Calidad — Luis García
    { id:4, subjectId:4, teacherId:3, group:'3-2', students:27 },               // Tópicos de Calidad — María López (second group, same subject)
    { id:5, subjectId:7, teacherId:null, group:'3-1', students:30 },            // Proyecto Integrador I — unassigned
    { id:6, subjectId:9, teacherId:3, group:'9-1', students:22 },               // Internet de las Cosas — María López
    { id:7, subjectId:14, teacherId:2, group:'9-1', students:24 },              // Proyecto Integrador III — Luis García (Luis's second subject)
    { id:8, subjectId:13, teacherId:5, group:'9-1', students:18 },              // Optativa III — Ana Torres (Ana's second subject)
  ],

  studentGroups: [
    { id:1, group:'1-1' },
    { id:2, group:'1-2' },
    { id:3, group:'1-3' },
    { id:4, group:'1-4' },
    { id:5, group:'1-5' },
    { id:6, group:'2-1' },
    { id:7, group:'2-2' },
    { id:8, group:'2-3' },
    { id:9, group:'2-4' },
    { id:10, group:'2-5' },
    { id:11, group:'3-1' },
    { id:12, group:'3-2' },
    { id:13, group:'3-3' },
    { id:14, group:'3-4' },
    { id:15, group:'3-5' },
    { id:16, group:'4-1' },
    { id:17, group:'4-2' },
    { id:18, group:'4-3' },
    { id:19, group:'4-4' },
    { id:20, group:'4-5' },
    { id:21, group:'5-1' },
    { id:22, group:'5-2' },
    { id:23, group:'5-3' },
    { id:24, group:'5-4' },
    { id:25, group:'5-5' },
    { id:26, group:'6-1' },
    { id:27, group:'6-2' },
    { id:28, group:'6-3' },
    { id:29, group:'6-4' },
    { id:30, group:'6-5' },
    { id:31, group:'7-1' },
    { id:32, group:'7-2' },
    { id:33, group:'7-3' },
    { id:34, group:'7-4' },
    { id:35, group:'7-5' },
    { id:36, group:'8-1' },
    { id:37, group:'8-2' },
    { id:38, group:'8-3' },
    { id:39, group:'8-4' },
    { id:40, group:'8-5' },
    { id:41, group:'9-1' },
    { id:42, group:'9-2' },
    { id:43, group:'9-3' },
    { id:44, group:'9-4' },
    { id:45, group:'9-5' },
  ],

  // Student group assignments. Subject/teacher visibility is derived from the assigned group.
  enrollments: [
    { studentId:1, groupId:11, career:'Tecnologías de la Información e Innovación Digital' },
    { studentId:7, groupId:41, career:'Tecnologías de la Información e Innovación Digital' },
  ],

  groupCalendars: [
    {
      id:1,
      groupId:1,
      sourceFilename:'horarioay26.pdf',
      period:'mayo-agosto 2026',
      program:'ING. EN TECNOLOGÍAS DE LA INFORMACIÓN',
      officialGroup:'TIID3-1',
      tutor:'MC. Iliana Amabely Silva Hernández',
      sourcePage:1,
      sourcePageCount:9,
      uploadedAt:'2026-07-08T09:19:00',
      uploadedBy:6,
      warnings:[],
      slots:[
        {day:'Lunes',startTime:'07:00',endTime:'07:50',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Lunes',startTime:'07:50',endTime:'08:40',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Lunes',startTime:'08:40',endTime:'09:30',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Lunes',startTime:'09:30',endTime:'10:20',subjectCode:'B-ING3-1',subjectName:'Inglés III',teacher:'Lcda. Rosa Elena Mejia Castro',room:'B-201'},
        {day:'Lunes',startTime:'10:50',endTime:'11:40',subjectCode:'E-BDD-1',subjectName:'Bases de Datos',teacher:'MC. Melissa Osuna Cárdenas',room:'SF'},
        {day:'Lunes',startTime:'11:40',endTime:'12:30',subjectCode:'E-BDD-1',subjectName:'Bases de Datos',teacher:'MC. Melissa Osuna Cárdenas',room:'SF'},
        {day:'Lunes',startTime:'12:30',endTime:'13:20',subjectCode:'T-DPTD-1',subjectName:'Desarrollo del Pensamiento y Toma de Decisiones',teacher:'MC. Lizette Peralta Partida',room:'B-210'},
        {day:'Lunes',startTime:'13:20',endTime:'14:10',subjectCode:'T-DPTD-1',subjectName:'Desarrollo del Pensamiento y Toma de Decisiones',teacher:'MC. Lizette Peralta Partida',room:'B-210'},
        {day:'Martes',startTime:'08:40',endTime:'09:30',subjectCode:'B-ING3-1',subjectName:'Inglés III',teacher:'Lcda. Rosa Elena Mejia Castro',room:'B-210'},
        {day:'Martes',startTime:'09:30',endTime:'10:20',subjectCode:'E-BDD-1',subjectName:'Bases de Datos',teacher:'MC. Melissa Osuna Cárdenas',room:'SF'},
        {day:'Martes',startTime:'10:50',endTime:'11:40',subjectCode:'E-BDD-1',subjectName:'Bases de Datos',teacher:'MC. Melissa Osuna Cárdenas',room:'SF'},
        {day:'Martes',startTime:'11:40',endTime:'12:30',subjectCode:'E-BDD-1',subjectName:'Bases de Datos',teacher:'MC. Melissa Osuna Cárdenas',room:'SF'},
        {day:'Martes',startTime:'12:30',endTime:'13:20',subjectCode:'E-PIN1-1',subjectName:'Proyecto Integrador I',teacher:'MC. Patricia Guadalupe Torrero Martínez',room:'D-104'},
        {day:'Martes',startTime:'13:20',endTime:'14:10',subjectCode:'E-PIN1-1',subjectName:'Proyecto Integrador I',teacher:'MC. Patricia Guadalupe Torrero Martínez',room:'D-104'},
        {day:'Miércoles',startTime:'07:00',endTime:'07:50',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Miércoles',startTime:'07:50',endTime:'08:40',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Miércoles',startTime:'08:40',endTime:'09:30',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Miércoles',startTime:'09:30',endTime:'10:20',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC2'},
        {day:'Miércoles',startTime:'10:50',endTime:'11:40',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC2'},
        {day:'Miércoles',startTime:'11:40',endTime:'12:30',subjectCode:'B-ING3-1',subjectName:'Inglés III',teacher:'Lcda. Rosa Elena Mejia Castro',room:'B-210'},
        {day:'Miércoles',startTime:'12:30',endTime:'13:20',subjectCode:'E-PIN1-1',subjectName:'Proyecto Integrador I',teacher:'MC. Patricia Guadalupe Torrero Martínez',room:'D-104'},
        {day:'Jueves',startTime:'07:50',endTime:'08:40',subjectCode:'B-ING3-1',subjectName:'Inglés III',teacher:'Lcda. Rosa Elena Mejia Castro',room:'B-210'},
        {day:'Jueves',startTime:'08:40',endTime:'09:30',subjectCode:'B-CIN-1',subjectName:'Cálculo Integral',teacher:'MC. Luis Mario Lizarraga Orozco',room:'B-309'},
        {day:'Jueves',startTime:'09:30',endTime:'10:20',subjectCode:'T-DPTD-1',subjectName:'Desarrollo del Pensamiento y Toma de Decisiones',teacher:'MC. Lizette Peralta Partida',room:'B-210'},
        {day:'Jueves',startTime:'11:40',endTime:'12:30',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC1'},
        {day:'Jueves',startTime:'12:30',endTime:'13:20',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC1'},
        {day:'Viernes',startTime:'07:00',endTime:'07:50',subjectCode:'E-POAO-1',subjectName:'Programación Orientada a Objetos',teacher:'Ing. Daniel Omar Cuellar Álvarez',room:'SF'},
        {day:'Viernes',startTime:'07:50',endTime:'08:40',subjectCode:'TUTORÍA',subjectName:'Tutoría',teacher:'MC. Iliana Amabely Silva Hernández',room:'B-201'},
        {day:'Viernes',startTime:'08:40',endTime:'09:30',subjectCode:'B-ING3-1',subjectName:'Inglés III',teacher:'Lcda. Rosa Elena Mejia Castro',room:'B-210'},
        {day:'Viernes',startTime:'09:30',endTime:'10:20',subjectCode:'T-DPTD-1',subjectName:'Desarrollo del Pensamiento y Toma de Decisiones',teacher:'MC. Lizette Peralta Partida',room:'B-201'},
        {day:'Viernes',startTime:'10:50',endTime:'11:40',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC1'},
        {day:'Viernes',startTime:'11:40',endTime:'12:30',subjectCode:'E-TCDS1',subjectName:'Tópicos de Calidad para el Diseño de Software',teacher:'MC. Gloria Irene Téllez Rodríguez',room:'CC1'},
        {day:'Viernes',startTime:'12:30',endTime:'13:20',subjectCode:'E-PIN1-1',subjectName:'Proyecto Integrador I',teacher:'MC. Patricia Guadalupe Torrero Martínez',room:'D-104'},
        {day:'Viernes',startTime:'13:20',endTime:'14:10',subjectCode:'B-CIN-1',subjectName:'Cálculo Integral',teacher:'MC. Luis Mario Lizarraga Orozco',room:'B-309'},
        {day:'Viernes',startTime:'14:10',endTime:'15:00',subjectCode:'B-CIN-1',subjectName:'Cálculo Integral',teacher:'MC. Luis Mario Lizarraga Orozco',room:'B-309'},
        {day:'Viernes',startTime:'15:00',endTime:'15:50',subjectCode:'B-CIN-1',subjectName:'Cálculo Integral',teacher:'MC. Luis Mario Lizarraga Orozco',room:'B-309'},
      ],
    },
  ],

  // Notes belong to a specific user (usuarioId).
  notes: [
    { id:1, userId:1, title:'Repasar integrales antes del parcial', date:'2026-07-07', info:'Enfocarme en integración por partes y sustitución trigonométrica.' },
  ],

  notifications: [
    { id:1, type:'system', sender:'Sistema Daino', subject:'Mantenimiento programado el 5 de julio', preview:'La plataforma no estará disponible de 2:00 a 4:00 AM...', time:'09:14 AM', read:false },
    { id:2, type:'system', sender:'Control escolar', subject:'Horario oficial disponible', preview:'El horario oficial de tu grupo ya puede consultarse en el calendario.', time:'Ayer', read:false },
    { id:3, type:'note', sender:'Recordatorio Daino', subject:'Tienes una nota pendiente para hoy', preview:'Repasar integrales antes del parcial...', time:'Ayer', read:false, date:'2026-07-07' },
    { id:4, type:'person', sender:'María López', subject:'Duda sobre la entrega del proyecto', preview:'Hola Ana, quería confirmar si el formato PDF es aceptado...', time:'Lun', read:true },
    { id:5, type:'system', sender:'Sistema Daino', subject:'Bienvenida a la nueva plataforma', preview:'Gracias por unirte a la comunidad universitaria Daino...', time:'20 jun', read:true },
  ],

};

// Dedicated teachers view model derived from DB.usuarios (rol:'teacher').
// View modules expect DB.profesores to expose these fields: academia,
// carreras, materias, bio, and tel.
DB.teachers = DB.users.filter(u => u.role === 'teacher').map(u => {
  const careersSet = new Set(
    DB.groups
      .filter(g => g.teacherId === u.id)
      .map(g => DB.subjects.find(m => m.id === g.subjectId)?.career)
      .filter(Boolean)
  );
  return {
    id: u.id,
    name: u.name,
    email: u.email,
    academy: u.academy,
    careers: [...careersSet],
    subjects: [],
    bio: '',
    phone: '',
    active: u.active,
  };
});

// Session is restored from a validated API token when the app reloads.
let SESSION = {
  loggedIn:false,
  role:null,       // 'student' | 'teacher' | 'admin'
  user:null,
  accessToken:null,
};
