// ============================================================
// DAINO - Mock data (prototype, no database connection)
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
    { id:7, name:'Juan Pérez', email:'juan.perez@upsin.edu.mx', password:'Alumno123', role:'student', studentNumber:'2023500221', career:'Mecatrónica', term:9, active:true },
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
    { id:4, subjectId:4, teacherId:3, group:'3-2', students:27 },               // Tópicos de Calidad — María López (2do grupo, mismo materia)
    { id:5, subjectId:7, teacherId:null, group:'3-1', students:30 },            // Proyecto Integrador I — sin asignar
    { id:6, subjectId:9, teacherId:3, group:'9-1', students:22 },               // Internet de las Cosas — María López
    { id:7, subjectId:14, teacherId:2, group:'9-1', students:24 },              // Proyecto Integrador III — Luis García (2da materia de Luis)
    { id:8, subjectId:13, teacherId:5, group:'9-1', students:18 },              // Optativa III — Ana Torres (2da materia de Ana)
  ],

  // Student subject enrollments for "current subjects".
  enrollments: [
    { studentId:1, subjectId:1 }, { studentId:1, subjectId:2 }, { studentId:1, subjectId:4 }, { studentId:1, subjectId:7 },
    { studentId:7, subjectId:9 }, { studentId:7, subjectId:14 }, { studentId:7, subjectId:13 },
  ],

  events: [
    { id:1, type:'event', title:'Examen Cálculo Integral · Grupo 6-1', date:'2026-07-08', time:'10:00', creator:'Luis García' },
    { id:2, type:'notice', title:'Semana cultural', date:'2026-07-10', time:'', creator:'Administración' },
    { id:3, type:'event', title:'Examen Programación Orientada a Objetos · Grupo 9-1', date:'2026-07-15', time:'12:00', creator:'María López' },
    { id:4, type:'event', title:'Entrega Proyecto Integrador', date:'2026-07-22', time:'23:59', creator:'María López' },
    { id:5, type:'notice', title:'Mantenimiento de plataforma', date:'2026-07-05', time:'02:00', creator:'Sistema' },
  ],

  // Notes belong to a specific user (usuarioId).
  notes: [
    { id:1, userId:1, title:'Repasar integrales antes del parcial', date:'2026-07-07', info:'Enfocarme en integración por partes y sustitución trigonométrica.' },
  ],

  notifications: [
    { id:1, type:'system', sender:'Sistema DAINO', subject:'Mantenimiento programado el 5 de julio', preview:'La plataforma no estará disponible de 2:00 a 4:00 AM...', time:'09:14 AM', read:false },
    { id:2, type:'event', sender:'Luis García', subject:'Examen Cálculo Integral · Grupo 6-1', preview:'Se ha agregado un nuevo evento a tu calendario: Examen...', time:'Ayer', read:false, date:'2026-07-08' },
    { id:3, type:'note', sender:'Recordatorio DAINO', subject:'Tienes una nota pendiente para hoy', preview:'Repasar integrales antes del parcial...', time:'Ayer', read:false, date:'2026-07-07' },
    { id:4, type:'person', sender:'María López', subject:'Duda sobre la entrega del proyecto', preview:'Hola Ana, quería confirmar si el formato PDF es aceptado...', time:'Lun', read:true },
    { id:5, type:'system', sender:'Sistema DAINO', subject:'Bienvenida a la nueva plataforma', preview:'Gracias por unirte a la comunidad universitaria DAINO...', time:'20 jun', read:true },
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

// Session (mutable, in-memory only)
let SESSION = {
  loggedIn:false,
  role:null,       // 'student' | 'teacher' | 'admin'
  user:null,
};
