// ============================================================
// DAINO — Mock data (prototipo, sin conexión a base de datos)
// Dominio institucional: @upsin.edu.mx
// Plan de estudios por cuatrimestres. Generaciones vigentes: 3°, 6° y 9°.
// El 6° cuatrimestre está en estadías (sin materias en curso).
// ============================================================

const EMAIL_DOMAIN = 'upsin.edu.mx';

const CARRERAS = [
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

  // Nota de prototipo: las contraseñas se guardan en texto plano solo para
  // fines de demostración. En un backend real nunca se haría así.
  usuarios: [
    { id:1, nombre:'Ana Pérez', correo:'ana.perez@upsin.edu.mx', password:'Alumno123', rol:'alumno', matricula:'2023500378', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:3, activo:true },
    { id:2, nombre:'Luis García', correo:'luis.garcia@upsin.edu.mx', password:'Profesor123', rol:'profesor', academia:'Ciencias Básicas', activo:true },
    { id:3, nombre:'María López', correo:'maria.lopez@upsin.edu.mx', password:'Profesor123', rol:'profesor', academia:'Tecnologías de la Información', activo:true },
    { id:4, nombre:'Carlos Hernández', correo:'carlos.hernandez@upsin.edu.mx', password:'Profesor123', rol:'profesor', academia:'Ciencias Básicas', activo:false },
    { id:5, nombre:'Ana Torres', correo:'ana.torres@upsin.edu.mx', password:'Profesor123', rol:'profesor', academia:'Idiomas', activo:true },
    { id:6, nombre:'Administrador Sistema', correo:'admin@upsin.edu.mx', password:'Admin123', rol:'admin', activo:true },
    { id:7, nombre:'Juan Pérez', correo:'juan.perez@upsin.edu.mx', password:'Alumno123', rol:'alumno', matricula:'2023500221', carrera:'Mecatrónica', cuatrimestre:9, activo:true },
  ],

  // Facultades (administrable desde Configuración)
  facultades: [
    { id:1, nombre:'Facultad de Ingeniería' },
    { id:2, nombre:'Facultad de Ciencias' },
  ],

  // Catálogo general de materias. La clave es general a la materia
  // (no a un grupo en particular) y puede impartirse en varios grupos
  // por distintos profesores.
  materias: [
    { id:1,  nombre:'Inglés III', clave:'ING-III', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:3, creditos:6, descripcion:'Desarrollo de habilidades comunicativas en inglés, nivel intermedio.' },
    { id:2,  nombre:'Desarrollo Del Pensamiento Y Toma De Decisiones', clave:'DPTD', carrera:'Administración', cuatrimestre:3, creditos:6, descripcion:'Herramientas para el análisis crítico y la toma de decisiones efectivas.' },
    { id:3,  nombre:'Cálculo Integral', clave:'CALC-INT', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:6, creditos:8, descripcion:'Técnicas de integración y sus aplicaciones en ingeniería.' },
    { id:4,  nombre:'Tópicos De Calidad Para El Diseño De Software', clave:'TCDS', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:3, creditos:7, descripcion:'Estándares y modelos de calidad aplicados al ciclo de vida del software.' },
    { id:5,  nombre:'Bases De Datos', clave:'BD', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:5, creditos:8, descripcion:'Diseño, normalización e implementación de bases de datos relacionales.' },
    { id:6,  nombre:'Programación Orientada A Objetos', clave:'POO', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:6, creditos:9, descripcion:'Principios de POO: herencia, polimorfismo, encapsulamiento y abstracción.' },
    { id:7,  nombre:'Proyecto Integrador I', clave:'PI-I', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:3, creditos:6, descripcion:'Proyecto aplicado que integra los conocimientos del primer bloque de la carrera.' },
    { id:8,  nombre:'Inglés VIII', clave:'ING-VIII', carrera:'Administración', cuatrimestre:8, creditos:6, descripcion:'Inglés avanzado orientado a negocios y comunicación profesional.' },
    { id:9,  nombre:'Internet De Las Cosas', clave:'IOT', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:9, creditos:8, descripcion:'Diseño e implementación de soluciones conectadas mediante sensores y redes.' },
    { id:10, nombre:'Evaluación De Proyectos De Tecnología', clave:'EPT', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:7, creditos:7, descripcion:'Metodologías para evaluar la viabilidad técnica, económica y social de proyectos tecnológicos.' },
    { id:11, nombre:'Ciencia De Datos', clave:'CD', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:6, creditos:9, descripcion:'Análisis exploratorio, modelado estadístico y visualización de datos.' },
    { id:12, nombre:'Tecnologías Disruptivas', clave:'TD', carrera:'Nanotecnología', cuatrimestre:8, creditos:6, descripcion:'Panorama de tecnologías emergentes y su impacto en distintas industrias.' },
    { id:13, nombre:'Optativa III', clave:'OPT-III', carrera:'Biotecnología', cuatrimestre:9, creditos:5, descripcion:'Materia optativa de especialización según el área de interés del estudiante.' },
    { id:14, nombre:'Proyecto Integrador III', clave:'PI-III', carrera:'Tecnologías de la Información e Innovación Digital', cuatrimestre:9, creditos:8, descripcion:'Proyecto final que integra las competencias adquiridas a lo largo de la carrera.' },
  ],

  // Grupos activos este cuatrimestre: relación muchos-a-muchos entre
  // materias y profesores. Solo existen grupos para generaciones vigentes
  // sin estadías (3° y 9°). El 6° cuatrimestre no tiene grupos activos.
  grupos: [
    { id:1, materiaId:1, profesorId:5, grupo:'3-1', alumnos:30 },               // Inglés III — Ana Torres
    { id:2, materiaId:2, profesorId:4, grupo:'3-1', alumnos:28 },               // Desarrollo del Pensamiento — Carlos Hernández
    { id:3, materiaId:4, profesorId:2, grupo:'3-1', alumnos:31 },               // Tópicos de Calidad — Luis García
    { id:4, materiaId:4, profesorId:3, grupo:'3-2', alumnos:27 },               // Tópicos de Calidad — María López (2do grupo, mismo materia)
    { id:5, materiaId:7, profesorId:null, grupo:'3-1', alumnos:30 },            // Proyecto Integrador I — sin asignar
    { id:6, materiaId:9, profesorId:3, grupo:'9-1', alumnos:22 },               // Internet de las Cosas — María López
    { id:7, materiaId:14, profesorId:2, grupo:'9-1', alumnos:24 },              // Proyecto Integrador III — Luis García (2da materia de Luis)
    { id:8, materiaId:13, profesorId:5, grupo:'9-1', alumnos:18 },              // Optativa III — Ana Torres (2da materia de Ana)
  ],

  // Inscripciones de alumnos a materias (para "Materias en curso")
  inscripciones: [
    { alumnoId:1, materiaId:1 }, { alumnoId:1, materiaId:2 }, { alumnoId:1, materiaId:4 }, { alumnoId:1, materiaId:7 },
    { alumnoId:7, materiaId:9 }, { alumnoId:7, materiaId:14 }, { alumnoId:7, materiaId:13 },
  ],

  eventos: [
    { id:1, tipo:'evento', titulo:'Examen Cálculo Integral · Grupo 6-1', fecha:'2026-07-08', hora:'10:00', creador:'Luis García' },
    { id:2, tipo:'aviso', titulo:'Semana cultural', fecha:'2026-07-10', hora:'', creador:'Administración' },
    { id:3, tipo:'evento', titulo:'Examen Programación Orientada a Objetos · Grupo 9-1', fecha:'2026-07-15', hora:'12:00', creador:'María López' },
    { id:4, tipo:'evento', titulo:'Entrega Proyecto Integrador', fecha:'2026-07-22', hora:'23:59', creador:'María López' },
    { id:5, tipo:'aviso', titulo:'Mantenimiento de plataforma', fecha:'2026-07-05', hora:'02:00', creador:'Sistema' },
  ],

  // Las notas pertenecen a un usuario específico (usuarioId)
  notas: [
    { id:1, usuarioId:1, titulo:'Repasar integrales antes del parcial', fecha:'2026-07-07', info:'Enfocarme en integración por partes y sustitución trigonométrica.' },
  ],

  correos: [
    { id:1, tipo:'sistema', de:'Sistema DAINO', asunto:'Mantenimiento programado el 5 de julio', preview:'La plataforma no estará disponible de 2:00 a 4:00 AM...', hora:'09:14 AM', leido:false },
    { id:2, tipo:'evento', de:'Luis García', asunto:'Examen Cálculo Integral · Grupo 6-1', preview:'Se ha agregado un nuevo evento a tu calendario: Examen...', hora:'Ayer', leido:false, fecha:'2026-07-08' },
    { id:3, tipo:'nota', de:'Recordatorio DAINO', asunto:'Tienes una nota pendiente para hoy', preview:'Repasar integrales antes del parcial...', hora:'Ayer', leido:false, fecha:'2026-07-07' },
    { id:4, tipo:'persona', de:'María López', asunto:'Duda sobre la entrega del proyecto', preview:'Hola Ana, quería confirmar si el formato PDF es aceptado...', hora:'Lun', leido:true },
    { id:5, tipo:'sistema', de:'Sistema DAINO', asunto:'Bienvenida a la nueva plataforma', preview:'Gracias por unirte a la comunidad universitaria DAINO...', hora:'20 jun', leido:true },
  ],

};

// Vista dedicada de profesores, derivada de DB.usuarios (rol:'profesor').
// app.js espera un arreglo DB.profesores con estos campos (academia, carreras,
// materias, bio, tel) para las vistas de Inicio, Profesores y Materias.
DB.profesores = DB.usuarios.filter(u => u.rol === 'profesor').map(u => {
  const carrerasSet = new Set(
    DB.grupos
      .filter(g => g.profesorId === u.id)
      .map(g => DB.materias.find(m => m.id === g.materiaId)?.carrera)
      .filter(Boolean)
  );
  return {
    id: u.id,
    nombre: u.nombre,
    correo: u.correo,
    academia: u.academia,
    carreras: [...carrerasSet],
    materias: [],
    bio: '',
    tel: '',
    activo: u.activo,
  };
});

// Session (mutable, in-memory only)
let SESSION = {
  loggedIn:false,
  role:null,       // 'alumno' | 'profesor' | 'admin'
  user:null,
};
