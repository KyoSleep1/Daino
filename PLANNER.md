# Plan de reconstrucción de Daino

## 1. Objetivo

Reconstruir Daino como una aplicación web monolítica con Spring MVC y Thymeleaf, descartando la implementación actual como base funcional, pero conservando en lo posible la apariencia, los estilos y la experiencia de las vistas actuales.

Al finalizar:

- Spring generará y devolverá el HTML de cada página.
- JavaScript se utilizará solamente para interacción visual y mejora progresiva.
- Las reglas de negocio, validaciones importantes y permisos vivirán en Java.
- El navegador dejará de mantener una base de datos global y de construir páginas completas con strings.
- La autenticación web utilizará sesión y cookies seguras, no JWT almacenado en `localStorage`.
- El dominio tendrá objetos con comportamiento, casos de uso y repositorios claramente separados.
- El código actual quedará aislado bajo `legacy/` y se usará sólo como referencia cuando sea necesario.

## 2. Principios de la reconstrucción

1. **El backend es la autoridad.** El navegador nunca decide si una operación está permitida.
2. **El HTML se escribe en plantillas.** No se concatenarán strings HTML dentro de controladores o servicios Java.
3. **Las páginas deben funcionar sin JavaScript de negocio.** JavaScript podrá mejorar modales, menús, selectores o actualizaciones parciales.
4. **Las reglas se colocan según su responsabilidad.** No todas las validaciones pertenecen a una entidad.
5. **La migración se realizará por módulos verticales.** Cada módulo debe quedar funcional antes de continuar con el siguiente.
6. **Se conservará JDBC inicialmente.** No se mezclará la reconstrucción web con una migración completa a JPA.
7. **El diseño actual es la referencia visual.** Se reutilizarán las clases CSS y el marcado siempre que sea viable.
8. **El código existente no condiciona la nueva arquitectura.** Se consulta, pero no se arrastra su estructura ni su lógica.
9. **Todo legado debe estar aislado.** Si una pieza anterior permanece en el repositorio, vivirá dentro de `legacy/`.

## 3. Estado actual

El flujo actual es:

```text
GET /
  -> index.html estático
  -> JavaScript carga partials y scripts
  -> JavaScript consulta endpoints JSON y /bootstrap
  -> los datos se almacenan en el objeto global DB
  -> JavaScript filtra y relaciona la información
  -> JavaScript genera HTML con strings e innerHTML
```

Problemas principales:

- El cliente conoce y ejecuta parte de las reglas de la aplicación.
- Existe duplicación de validaciones entre Java y JavaScript.
- `/bootstrap` envía grandes cantidades de información para que el cliente las relacione.
- Los modelos Java son principalmente contenedores con getters y setters.
- Los servicios mezclan reglas de negocio, SQL, transacciones y mapeo.
- JWT se almacena en `localStorage` y CSRF está deshabilitado.
- La verificación de registro no compara correctamente el código recibido.
- El flujo de recuperación de contraseña requiere autenticación aunque se presenta como público.
- La interpolación de datos en strings HTML incrementa el riesgo de XSS.

La suite actual del backend pasa con:

```bash
cd backend
./gradlew test
```

## 4. Arquitectura objetivo

### 4.1 Flujo de lectura

```text
Navegador
   -> GET /materias?facultyId=1&page=1
   -> Controller MVC
   -> Caso de uso
   -> Repositorios
   -> MariaDB
   -> ViewModel
   -> Plantilla Thymeleaf
   -> HTML
```

### 4.2 Flujo de escritura

```text
Formulario HTML
   -> POST /admin/materias
   -> Controller MVC valida el formato del formulario
   -> Caso de uso coordina la operación
   -> Dominio protege sus invariantes
   -> Repositorio persiste los cambios
   -> Redirect a una ruta GET
```

Se utilizará el patrón **POST -> Redirect -> GET** para evitar envíos duplicados.

### 4.3 Paquetes Java propuestos

```text
backend/src/main/java/com/daino/app
├── domain
│   ├── user
│   ├── academic
│   ├── schedule
│   └── notification
├── application
│   ├── auth
│   ├── subject
│   ├── teacher
│   ├── user
│   ├── schedule
│   └── notification
├── infrastructure
│   └── persistence
│       └── jdbc
└── web
    ├── controller
    ├── form
    ├── viewmodel
    └── advice
```

### 4.4 Recursos web propuestos

```text
backend/src/main/resources
├── templates
│   ├── fragments
│   ├── auth
│   ├── home
│   ├── subjects
│   ├── teachers
│   ├── users
│   ├── faculties
│   ├── notifications
│   ├── calendar
│   ├── settings
│   └── profile
└── static
    ├── css
    ├── js
    └── assets
```

## 5. Distribución de responsabilidades

### Entidades

Protegen su estado y permiten cambios mediante métodos con intención.

Ejemplos:

- `User.activate()` y `User.deactivate()`.
- `AcademicPeriod.contains(date)`.
- `OfficialSchedule.resolveWarning(...)`.
- `OfficialSchedule.assignOffering(...)`.
- `OfficialSchedule.publish(...)`.
- `OfficialSchedule.archive(...)`.

No deben existir setters públicos que permitan dejar el objeto en un estado inválido.

### Objetos de valor

Validan, normalizan y representan un valor específico.

Ejemplos:

- `FullName`.
- `InstitutionalEmail`.
- `StudentNumber`.
- `SubjectCode`.
- `AcademicPeriodId`.
- `ScheduleStatus`.

### Servicios de dominio

Contienen reglas que involucran más de una entidad y que no pertenecen naturalmente a una sola.

Ejemplos:

- Verificar si un grupo puede recibir una oferta académica.
- Determinar coincidencias entre un bloque extraído del PDF y una oferta académica.
- Crear la estructura inicial de grupos de una facultad.

### Casos de uso

Coordinan una operación completa y sus transacciones.

Ejemplos:

- `RegisterStudent`.
- `CreateSubject`.
- `AssignTeacherToOffering`.
- `UploadOfficialSchedule`.
- `PublishOfficialSchedule`.
- `CreateNotification`.

### Repositorios

Ocultan JDBC y el esquema de persistencia.

```text
SubjectRepository
└── JdbcSubjectRepository

UserRepository
└── JdbcUserRepository

OfficialScheduleRepository
└── JdbcOfficialScheduleRepository
```

### Controladores MVC

Únicamente deben:

- Leer parámetros HTTP.
- Recibir formularios.
- Ejecutar casos de uso.
- Agregar ViewModels al `Model`.
- Seleccionar una plantilla o redirección.

### ViewModels

Contienen exclusivamente los datos necesarios para una página. No se enviará un objeto equivalente a todo `/bootstrap`.

## 6. Estrategia de reconstrucción y manejo del legado

La decisión actual ya no es coexistir por largo tiempo con la aplicación anterior, sino reconstruir desde la arquitectura objetivo y dejar lo previo únicamente como material de referencia.

Lineamientos:

- Todo lo que hoy existe podrá descartarse como base funcional.
- Sólo se preservará activamente el diseño visual, assets y referencias de flujo.
- El código anterior se moverá a `legacy/` cuando siga siendo útil consultarlo.
- La nueva implementación vivirá fuera de `legacy/` y será la única considerada productiva.
- No se trasladará la lógica de negocio del cliente viejo; se rediseñará en Java.

Estructura conceptual durante la transición:

```text
/legacy/**  -> implementación anterior congelada para consulta
/backend/** -> nueva aplicación Spring Boot MVC
```

Reglas de uso para `legacy/`:

1. `legacy/` no recibe nuevas funcionalidades.
2. `legacy/` no define contratos ni arquitectura de la nueva aplicación.
3. `legacy/` sólo sirve para extraer diseño, copy, comportamiento observable o reglas a reinterpretar correctamente.
4. Si un fragmento se reutiliza, se adapta al modelo nuevo; no se copia su lógica cliente.

## 7. Fases de implementación

## Fase 0 — Asegurar la línea base

### Tareas

- [x] Preservar la refactorización actualmente pendiente en Git.
- [x] Usar la rama exclusiva `refactor` indicada por el propietario del proyecto.
- [x] Confirmar que `./gradlew test` pasa antes de modificar arquitectura.
- [x] Inventariar todas las pantallas actuales.
- [x] Inventariar las acciones disponibles por rol.
- [x] Registrar rutas JSON actuales y sus consumidores.
- [x] Identificar reglas duplicadas entre Java y JavaScript.
- [x] Conservar capturas o referencias visuales de las pantallas principales.

### Criterio de finalización

- [x] Existe una referencia verificable del comportamiento y apariencia actuales.
- [x] La suite inicial pasa.
- [x] El trabajo pendiente anterior no se pierde ni se mezcla accidentalmente.

### Resultado ejecutado

Fecha de la línea base: **2026-07-14**.

| Elemento | Resultado |
|---|---|
| Rama de trabajo | `refactor`, seleccionada expresamente como rama de la reconstrucción |
| Commit de línea base | `76c424b` — `refactor: move to mvc` |
| Estado inicial | Árbol de trabajo limpio antes de crear los artefactos de esta fase |
| Comando de prueba | `cd backend && ./gradlew test` |
| Resultado | `BUILD SUCCESSFUL`; cinco tareas verificadas |
| Frontend de referencia | `http://127.0.0.1:5173/?mockData=true` |
| Fuente visual | Datos mock locales; no representa información de producción |

### Inventario de pantallas

#### Autenticación pública

El partial `legacy/frontend/partials/auth.html` contiene ocho estados visuales:

| Estado actual | Propósito | Destino MVC propuesto |
|---|---|---|
| `loading` | Pantalla transitoria de carga | Se elimina o se conserva sólo como mejora visual |
| `login` | Inicio de sesión | `GET /login` |
| `register` | Registro de alumno | `GET /registro` |
| `recover` | Solicitud de recuperación | `GET /recuperar-contrasena` |
| `recover-code` | Captura de código | Parte del flujo de recuperación |
| `recover-newpass` | Nueva contraseña | `GET /restablecer-contrasena` |
| `verify` | Verificación de registro | `GET /verificacion` |
| `verified` | Confirmación de cuenta | Página o mensaje flash posterior a la verificación |

#### Aplicación autenticada

| Vista actual | Alumno | Profesor | Administrador | Archivo renderizador actual |
|---|:---:|:---:|:---:|---|
| Inicio | Sí | Sí | Sí | `legacy/frontend/js/views/home.js` |
| Profesores | Sí | Sí | Sí | `legacy/frontend/js/views/teachers.js` |
| Materias | Sí | Sí | Sí | `legacy/frontend/js/views/subjects.js` |
| Calendario | Sí | Sí | Sí | `legacy/frontend/js/views/calendar.js` |
| Notificaciones | Sí | Sí | Sí | `legacy/frontend/js/views/notifications.js` |
| Usuarios | No | No | Sí | `legacy/frontend/js/views/users.js` |
| Facultades | No | No | Sí | `legacy/frontend/js/views/settings.js` |
| Configuración | No | No | Sí | `legacy/frontend/js/views/settings.js` |
| Mi cuenta | Sí | Sí | Sí | `legacy/frontend/js/views/profile.js` |
| Acceso denegado | Según intento | Según intento | Según intento | `legacy/frontend/js/views/status.js` |

### Inventario de acciones por rol

| Área | Alumno | Profesor | Administrador |
|---|---|---|---|
| Inicio | Consultar horario, profesores, materias y avisos propios | Consultar grupos, horarios y avisos propios | Consultar estadísticas, horarios y avisos; abrir carga de PDF |
| Profesores | Listar, filtrar, activar “Mis profesores” y ver detalle | Listar, filtrar, ver detalle y la UI intenta permitir editar el perfil propio | Listar, crear, editar, asignar ofertas y eliminar profesores |
| Materias | Listar, filtrar, activar “Mis materias” y ver detalle | Listar, filtrar, ver detalle y la UI intenta permitir editar materias asignadas | CRUD de materias y administración de ofertas académicas |
| Calendario | Navegar por mes, consultar horario publicado y CRUD de notas propias | Navegar por mes, consultar horarios visibles y CRUD de notas propias | Todo lo anterior, carga de PDF, revisión, resolución, publicación y archivado |
| Notificaciones | Listar, cambiar carpeta, abrir y marcar como leídas | Igual que alumno | Igual que alumno, además crear notificaciones y elegir destinatarios |
| Usuarios | Sin acceso | Sin acceso | Listar, crear, editar, cambiar grupo, activar/desactivar y eliminar |
| Facultades | Sin acceso | Sin acceso | Listar, crear, editar y eliminar |
| Configuración | Sin acceso | Sin acceso | Habilitar o deshabilitar el autoregistro |
| Mi cuenta | Editar nombre, cambiar contraseña, cambiar tema y cerrar sesión | Igual que alumno | Igual que alumno |
| Funciones compartidas | Búsqueda, paginación, sidebar, modales, tema y logout | Búsqueda, paginación, sidebar, modales, tema y logout | Búsqueda, paginación, sidebar, modales, tema y logout |

El router de acciones actual está centralizado en `legacy/frontend/js/core/actions.js`. La autorización visual se distribuye entre `legacy/frontend/js/core/shell.js` y condiciones `SESSION.role` dentro de cada vista.

### Inventario de rutas JSON y consumidores

| Grupo de rutas actual | Operaciones | Consumidor actual | Observación para la migración |
|---|---|---|---|
| `/auth/*` | Login, registro, verificación, sesión actual y recuperación | `legacy/frontend/js/auth/auth.js` mediante `DainoApi` | Se reemplaza por formularios MVC y sesión |
| `/bootstrap/catalog` | Catálogo público inicial | `initializeDainoData()` | Se reemplaza por modelos específicos de login/registro |
| `/bootstrap` | Usuarios, profesores, materias, ofertas, grupos, horarios, notas, facultades, períodos, configuración y notificaciones | Login, restauración de sesión y `refreshBootstrap()` | Es la principal dependencia global que debe desaparecer |
| `/users/*` | CRUD, perfil, contraseña y grupo | `legacy/frontend/js/views/users.js` y `profile.js` mediante `DainoApi` | Se reemplaza por páginas y formularios MVC |
| `/teachers/*` | Lista, filtros, creación, edición y eliminación | `legacy/frontend/js/views/teachers.js` mediante `DainoApi` | El listado normal se obtiene principalmente desde `/bootstrap` |
| `/subjects/*` | Lista y CRUD de materias | `legacy/frontend/js/views/subjects.js` mediante `DainoApi` | El listado normal se obtiene principalmente desde `/bootstrap` |
| `/course-offerings/*` | Consulta y CRUD de ofertas | `legacy/frontend/js/views/subjects.js` y `teachers.js` | Se convierte en casos de uso académicos |
| `/faculties/*` | Lista, grupos y CRUD | Registro y `legacy/frontend/js/views/settings.js` | Catálogo necesario para formularios y administración |
| `/academic-periods/*` | Lista, período actual y generación | Sin llamada directa desde `api-client.js`; llega por `/bootstrap` | Se reemplaza por consultas específicas y administración MVC |
| `/settings` | Consultar y modificar autoregistro | `legacy/frontend/js/views/settings.js`; lectura por `/bootstrap` | Página restringida al administrador |
| `/notifications/*` | Lista, creación, contador y lectura | `legacy/frontend/js/views/notifications.js`; listado por `/bootstrap` | Se reemplaza por página y fragments HTML |
| `/calendar` | Agregado de notas y horarios | Sin llamada directa desde `api-client.js`; llega por `/bootstrap` | Se reemplaza por ViewModel mensual |
| `/schedules/*` | Consulta, carga, revisión, publicación y archivo | `legacy/frontend/js/views/calendar.js` mediante `DainoApi` | Se migra al final por su complejidad |
| `/notes/*` | CRUD de notas personales | `legacy/frontend/js/views/calendar.js` mediante `DainoApi` | El backend ya obtiene el propietario desde la sesión JWT |
| `/system/health` y `/system/database` | Estado de servicio y base de datos | Sin consumidor activo en `api-client.js` | Se conservan como endpoints técnicos; database permanece restringido |

El punto único de acceso del cliente es `legacy/frontend/js/data/api-client.js`. Sus escrituras llaman rutas específicas y después reconstruyen o refrescan partes del objeto global `DB`.

### Reglas duplicadas detectadas

| Regla | Implementación en cliente | Implementación en servidor | Destino propuesto |
|---|---|---|---|
| Correo `@upsin.edu.mx` | `validateEmailUpsin()` y formularios | `ValidationUtils.validateInstitutionalEmail()` | Objeto de valor `InstitutionalEmail` |
| Matrícula numérica para alumno | Registro y formularios de usuarios | `AuthService` y `UserService` | `StudentNumber` o política de registro |
| Nombre completo y normalización | `validateName()` en varios formularios | `validateFullName()` y `normalizeName()` | Objeto de valor `FullName` |
| Contraseña fuerte | Regex repetida en registro y usuarios | `validateStrongPassword()` | Política de contraseña en Java; cliente sólo como ayuda visual |
| Confirmación de contraseña | Registro, recuperación, usuarios y perfil | `AuthService` y `UserService` | Form DTO y caso de uso |
| Facultad y grupo compatibles | Registro y usuarios | `AuthService`, `UserService` y `AcademicService` | Regla de dominio académica |
| Créditos no negativos | Inputs numéricos del cliente | `AcademicService.positiveOrZero()` | Invariante de `Subject` |
| Archivo PDF válido | Extensión/MIME en calendario | `ScheduleService.validatePdfUpload()` | Servidor como autoridad; cliente conserva feedback inmediato |
| Visibilidad de horarios | Helpers basados en `SESSION.role` | `ScheduleService.visibleSchedules()` | Consulta autorizada del servidor |
| Publicación sin pendientes | Botones y estado visual | `ScheduleService.publishSchedule()` | Invariante/transición de `OfficialSchedule` |
| Propiedad de notas | Filtros por `SESSION.user.id` | `UserNoteService` | Autorización y caso de uso en servidor |
| Acceso administrativo | Ocultamiento de navegación y botones | `CurrentUser.requireAdmin()` | Spring Security más autorización de aplicación |

### Inconsistencias que la reconstrucción debe resolver

1. `AuthService.startRegistration()` guarda el código `12345`, pero `verifyRegistration()` no compara el código recibido con `verification_code`. La prueba actual acepta `98765` y documenta accidentalmente el error.
2. La recuperación se presenta como pública, pero `/auth/recover-password` no está permitido públicamente y además exige `CurrentUser`.
3. La UI permite que un profesor intente editar su perfil propio, pero `TeacherController.update()` exige administrador.
4. La UI permite que un profesor intente editar una materia asignada, pero `SubjectController.updateSubject()` exige administrador.
5. `ValidationUtils.CAREERS` duplica un catálogo que también existe en la base de datos mediante facultades.
6. La validación está acoplada a HTTP porque `ValidationUtils` lanza directamente `ApiException`; el dominio nuevo debe usar excepciones propias.
7. La construcción de HTML con datos interpolados en JavaScript no escapa consistentemente contenido; Thymeleaf deberá utilizar `th:text` por defecto.

### Referencias visuales

Las capturas están documentadas en `docs/baseline/screenshots/README.md` y fueron generadas desde la aplicación actual con datos mock.

| Referencia | Archivo |
|---|---|
| Login | `docs/baseline/screenshots/auth-login.png` |
| Inicio de alumno | `docs/baseline/screenshots/student-home.png` |
| Inicio de profesor | `docs/baseline/screenshots/teacher-home.png` |
| Inicio de administrador | `docs/baseline/screenshots/admin-home.png` |
| Profesores | `docs/baseline/screenshots/admin-teachers.png` |
| Materias | `docs/baseline/screenshots/admin-subjects.png` |
| Calendario | `docs/baseline/screenshots/admin-calendar.png` |
| Notificaciones | `docs/baseline/screenshots/admin-notifications.png` |
| Usuarios | `docs/baseline/screenshots/admin-users.png` |
| Facultades | `docs/baseline/screenshots/admin-faculties.png` |
| Configuración | `docs/baseline/screenshots/admin-settings.png` |
| Mi cuenta | `docs/baseline/screenshots/admin-profile.png` |

## Fase 1 — Aislar el legado y fijar la frontera

### Tareas

- [x] Crear la carpeta `legacy/` como contenedor oficial del sistema anterior.
- [x] Mover a `legacy/` el frontend cliente actual y cualquier artefacto previo que quede sólo como referencia.
- [x] Dejar documentado en este plan qué piezas se conservan por diseño y qué piezas se descartan como base funcional.
- [x] Identificar explícitamente los assets, estilos y fragmentos visuales que sí se reutilizarán.
- [x] Confirmar que el código productivo nuevo queda fuera de `legacy/`.

### Criterio de finalización

- [x] El sistema anterior quedó claramente separado bajo `legacy/`.
- [x] Ya no existe ambigüedad entre legado de consulta y código nuevo.
- [x] La nueva implementación puede avanzar sin depender estructuralmente del proyecto anterior.

### Resultado ejecutado

Fecha de ejecución: **2026-07-15**.

| Elemento | Resultado |
|---|---|
| Carpeta de legado | Se creó `legacy/` como frontera oficial del sistema anterior |
| Frontend legado | `frontend/` se movió completo a `legacy/frontend/` |
| Documentación local del legado | Se agregó `legacy/README.md` con reglas de uso |
| Frontera de build | `backend/build.gradle` dejó de copiar `../frontend` hacia `static/` |
| Código productivo activo | La única base activa para la reconstrucción permanece fuera de `legacy/`, dentro de `backend/` |

### Referencias visuales y estructurales a reutilizar

Piezas que sí se conservarán como referencia para la nueva web:

- Assets: `legacy/frontend/assets/logo.png` y `legacy/frontend/assets/daino-form-header.png`.
- Estilos base: `legacy/frontend/css/styles.css`, `base/`, `layout/`, `components/`, `utilities/` y `views/`.
- Fragmentos de marcado: `legacy/frontend/partials/app-shell.html`, `auth.html` y `overlays.html`.

Piezas que quedan descartadas como base funcional:

- Todo `legacy/frontend/js/**`.
- La carga dinámica de partials.
- `legacy/frontend/js/data/api-client.js`.
- `legacy/frontend/js/core/render.js`.
- El objeto global `DB`.

## Fase 2 — Base de Spring MVC y Thymeleaf

### Tareas

- [x] Agregar `spring-boot-starter-thymeleaf`.
- [x] Crear `templates/` y `static/`.
- [x] Migrar CSS, logo, fuentes e iconos.
- [x] Crear el layout principal.
- [x] Convertir el sidebar en fragment Thymeleaf.
- [x] Convertir la topbar en fragment Thymeleaf.
- [x] Crear fragments para mensajes, errores y paginación.
- [x] Crear páginas 403, 404 y 500.
- [x] Configurar mensajes flash para operaciones exitosas o fallidas.
- [x] Verificar que los recursos estáticos funcionen desde el JAR.

### Criterio de finalización

- [x] Spring devuelve una página HTML de prueba con el layout y los estilos actuales.
- [x] La página se visualiza correctamente sin cargar `page-loader.js`.

### Resultado ejecutado

Fecha de ejecución: **2026-07-15**.

| Elemento | Resultado |
|---|---|
| Dependencia MVC | Se agregó `spring-boot-starter-thymeleaf` |
| Página de prueba | `GET /` renderiza `templates/home/preview.html` desde Spring MVC |
| Layout | `templates/fragments/layout.html` compone sidebar, topbar, mensajes y contenido |
| Fragments | Sidebar, topbar, mensajes flash, paginación e iconos SVG quedaron como fragments Thymeleaf |
| Recursos estáticos | CSS y assets del legado se copiaron a `backend/src/main/resources/static/` |
| Páginas de error | Se agregaron plantillas `403`, `404` y `500` |
| JavaScript legado | La página de prueba no carga `page-loader.js`; sólo usa `static/js/app-shell.js` para abrir/cerrar el sidebar móvil |
| Verificación JAR | `./gradlew bootJar` generó el JAR con `BOOT-INF/classes/static/css/styles.css`, `BOOT-INF/classes/static/assets/logo.png` y las plantillas Thymeleaf |

## Fase 3 — Autenticación web

### Rutas objetivo

```text
GET  /login
POST /login
POST /logout

GET  /registro
POST /registro

GET  /verificacion
POST /verificacion

GET  /recuperar-contrasena
POST /recuperar-contrasena
GET  /restablecer-contrasena
POST /restablecer-contrasena
```

### Tareas

- [ ] Implementar autenticación de Spring Security basada en sesión.
- [ ] Crear adaptador `UserDetailsService` o equivalente.
- [ ] Crear la plantilla de login conservando el diseño actual.
- [ ] Crear formularios de registro y verificación.
- [ ] Crear flujo público de recuperación de contraseña.
- [ ] Habilitar CSRF para formularios web.
- [ ] Usar logout mediante POST.
- [ ] Configurar cookies `HttpOnly`, `Secure` y `SameSite` según el entorno.
- [ ] Eliminar el token de `localStorage` en la nueva web.
- [ ] Generar códigos de verificación reales.
- [ ] Comparar el código recibido con el registrado.
- [ ] Validar expiración y uso único del código.
- [ ] Evitar revelar si un correo existe durante la recuperación.
- [ ] Agregar pruebas de autenticación, expiración y permisos.

### Criterio de finalización

- Un usuario puede registrarse, verificar su cuenta, iniciar sesión y cerrar sesión usando páginas HTML.
- Un usuario puede recuperar su contraseña sin estar autenticado.
- Las rutas privadas redirigen a `/login`.

## Fase 4 — Patrón de dominio, aplicación y repositorios

Esta fase establece el patrón inicial; después se repetirá dentro de cada módulo.

### Tareas

- [ ] Crear excepciones de dominio independientes de HTTP.
- [ ] Implementar `FullName`.
- [ ] Implementar `InstitutionalEmail`.
- [ ] Implementar `StudentNumber`.
- [ ] Eliminar validaciones de catálogo hardcodeadas cuando la base de datos sea la fuente real.
- [ ] Definir interfaces de repositorio en el dominio o capa de aplicación.
- [ ] Mover SQL a implementaciones JDBC.
- [ ] Separar modelos de dominio de DTO, formularios y ViewModels.
- [ ] Eliminar setters públicos innecesarios.
- [ ] Agregar pruebas unitarias de invariantes.
- [ ] Revisar si se elimina la dependencia JPA que actualmente no se utiliza.

### Criterio de finalización

- El registro/autenticación y el primer módulo académico siguen el mismo patrón arquitectónico.
- El dominio no depende de Spring MVC, JDBC ni clases HTTP.

## Fase 5 — Inicio y Materias

Este será el primer módulo vertical completamente migrado.

### Rutas objetivo

```text
GET  /inicio
GET  /materias
GET  /materias/{id}

GET  /admin/materias/nueva
POST /admin/materias

GET  /admin/materias/{id}/editar
POST /admin/materias/{id}

POST /admin/materias/{id}/eliminar
```

### Tareas de Inicio

- [ ] Crear un ViewModel de inicio por rol.
- [ ] Calcular estadísticas desde casos de consulta Java.
- [ ] Renderizar horarios, grupos, profesores, materias y avisos desde Thymeleaf.
- [ ] Mantener las tarjetas y estilos actuales.

### Tareas de Materias

- [ ] Crear `Subject` como entidad de dominio.
- [ ] Crear `SubjectCode`.
- [ ] Crear `SubjectRepository` y `JdbcSubjectRepository`.
- [ ] Crear casos de uso para listar, consultar, crear, editar y eliminar.
- [ ] Crear ViewModel de listado.
- [ ] Implementar filtro por facultad mediante query parameters.
- [ ] Implementar “Mis materias” desde el backend.
- [ ] Implementar paginación en servidor.
- [ ] Crear detalle de materia.
- [ ] Mostrar ofertas y profesores relacionados.
- [ ] Crear formularios de alta y edición.
- [ ] Mostrar errores de validación junto a cada campo.
- [ ] Aplicar permisos de administración en Spring Security y en los casos de uso.
- [ ] Conservar el modal mediante fragmento HTML o utilizar una página de detalle como fallback.

### Criterio de finalización

- La pantalla de materias no utiliza `/bootstrap`.
- La pantalla no construye tarjetas desde JavaScript.
- Ver el código fuente de la respuesta muestra las materias ya renderizadas.
- La pantalla funciona sin JavaScript, excepto mejoras visuales opcionales.

## Fase 6 — Profesores

### Tareas

- [ ] Crear entidad o agregado de profesor.
- [ ] Separar usuario, perfil docente y asignaciones académicas.
- [ ] Crear repositorio JDBC.
- [ ] Crear listado y filtros en servidor.
- [ ] Crear detalle del profesor.
- [ ] Crear edición del perfil.
- [ ] Crear asignación de ofertas académicas.
- [ ] Aplicar permisos de profesor propietario y administrador.
- [ ] Migrar los modales actuales a fragments o páginas MVC.
- [ ] Agregar pruebas por rol.

### Criterio de finalización

- Profesores se consulta y administra sin estado académico en JavaScript.

## Fase 7 — Usuarios, Facultades, Configuración y Perfil

### Usuarios

- [ ] Listar usuarios con paginación y filtros en servidor.
- [ ] Crear usuarios.
- [ ] Editar usuarios sin permitir cambios de rol inválidos.
- [ ] Activar y desactivar mediante comportamiento de dominio.
- [ ] Eliminar usuarios con confirmación y POST.
- [ ] Impedir que el administrador se modifique de forma insegura.

### Facultades y grupos

- [ ] Crear, editar y desactivar facultades.
- [ ] Modelar la generación de grupos como política o servicio de dominio.
- [ ] Validar relaciones entre facultad y grupo.
- [ ] Evitar catálogos duplicados en constantes Java.

### Configuración

- [ ] Migrar la configuración de autoregistro.
- [ ] Crear objeto o servicio de configuración de aplicación.
- [ ] Restringir la página al administrador.

### Perfil

- [ ] Renderizar perfil desde Java.
- [ ] Editar nombre y datos permitidos.
- [ ] Cambiar contraseña verificando la contraseña actual.
- [ ] Evitar exponer hashes o campos sensibles en ViewModels.

### Criterio de finalización

- Toda la administración básica funciona mediante formularios y HTML del servidor.

## Fase 8 — Notificaciones

### Rutas objetivo

```text
GET  /notificaciones
GET  /notificaciones/{id}
POST /notificaciones/{id}/leer
POST /notificaciones/leer-todas

GET  /admin/notificaciones/nueva
POST /admin/notificaciones
```

### Tareas

- [ ] Crear consulta paginada de notificaciones del usuario autenticado.
- [ ] Calcular el contador de no leídas en Java.
- [ ] Crear detalle y marcado como leída.
- [ ] Implementar “marcar todas” mediante POST.
- [ ] Crear notificaciones para destinatarios individuales, grupos o roles.
- [ ] Validar destinatarios en el backend.
- [ ] Actualizar el badge con una página completa o fragmento HTML.
- [ ] Agregar pruebas de privacidad entre usuarios.

### Criterio de finalización

- El usuario sólo recibe notificaciones que le corresponden.
- El navegador no calcula destinatarios ni permisos.

## Fase 9 — Calendario, notas y horarios oficiales

### Rutas objetivo

```text
GET  /calendario?year=2026&month=7
GET  /calendario/dia/{fecha}

POST /notas
POST /notas/{id}
POST /notas/{id}/eliminar

GET  /admin/horarios/subir
POST /admin/horarios/subir
GET  /admin/horarios/{id}/revisar
POST /admin/horarios/{id}/bloques/{slotId}
POST /admin/horarios/{id}/advertencias/{warningId}/resolver
POST /admin/horarios/{id}/publicar
POST /admin/horarios/{id}/archivar
```

### Dominio de horarios

- [ ] Sustituir estados `String` por `ScheduleStatus`.
- [ ] Encapsular slots y advertencias dentro de `OfficialSchedule`.
- [ ] Implementar `hasPendingReview()`.
- [ ] Implementar `resolveWarning(...)`.
- [ ] Implementar `assignOffering(...)`.
- [ ] Implementar `publish(...)`.
- [ ] Implementar `archive(...)`.
- [ ] Impedir publicar horarios incompletos desde el dominio.
- [ ] Separar análisis de PDF, coincidencias y persistencia.

### Vista de calendario

- [ ] Generar el mes desde Java.
- [ ] Navegar por año y mes con parámetros de consulta.
- [ ] Renderizar notas y horarios visibles para el usuario.
- [ ] Crear y editar notas con formularios.
- [ ] Mantener el detalle de día mediante fragmento o página.
- [ ] Mantener el selector visual de fecha/hora como mejora opcional.

### Importación PDF

- [ ] Mantener carga multipart.
- [ ] Validar tipo, tamaño y nombre del archivo.
- [ ] Detectar períodos, facultades y grupos.
- [ ] Crear borradores de horario.
- [ ] Mostrar advertencias mediante HTML.
- [ ] Permitir resolver coincidencias.
- [ ] Publicar sólo cuando el dominio lo permita.
- [ ] Agregar pruebas del parser y del flujo de publicación.

### Criterio de finalización

- Calendario y horarios funcionan sin depender del estado global del cliente.
- Las reglas de publicación están protegidas por el dominio.

## Fase 10 — Limpieza final del legado

### Tareas

- [ ] Eliminar `BootstrapController` si ya no tiene consumidores.
- [ ] Eliminar el objeto global `DB`.
- [ ] Eliminar `api-client.js` de la aplicación web.
- [ ] Eliminar `render.js`.
- [ ] Eliminar los módulos `views/*.js` reemplazados.
- [ ] Eliminar datos mock del navegador.
- [ ] Eliminar carga dinámica de partials y scripts.
- [ ] Eliminar JWT si la API externa ya no es necesaria.
- [ ] Eliminar CORS si todo se sirve desde el mismo origen.
- [ ] Decidir si `legacy/` se conserva sólo en Git histórico o si permanece en el repositorio.
- [ ] Si ya no aporta valor, eliminar `legacy/` del árbol activo.
- [ ] Simplificar el proceso de Gradle para usar directamente `templates/` y `static/`.

### JavaScript que puede permanecer

- [ ] Tema claro/oscuro.
- [ ] Sidebar móvil.
- [ ] Apertura y cierre visual de modales.
- [ ] Selector de fecha y hora.
- [ ] Confirmaciones visuales.
- [ ] HTMX o `fetch` exclusivamente para solicitar fragments HTML.

### Criterio de finalización

- Ningún archivo JavaScript contiene reglas de negocio, autorización o relaciones académicas.

## Fase 11 — Calidad, seguridad y despliegue

### Pruebas

- [ ] Pruebas unitarias de objetos de valor.
- [ ] Pruebas unitarias de entidades y transiciones.
- [ ] Pruebas de casos de uso.
- [ ] Pruebas de repositorios JDBC.
- [ ] Pruebas MVC con `MockMvc`.
- [ ] Pruebas de formularios inválidos.
- [ ] Pruebas de permisos por rol.
- [ ] Pruebas de sesión y CSRF.
- [ ] Pruebas de importación PDF.
- [ ] Pruebas visuales o checklist de comparación con las vistas anteriores.

### Seguridad

- [ ] Verificar escape de contenido en Thymeleaf con `th:text`.
- [ ] Evitar `th:utext` salvo contenido previamente sanitizado.
- [ ] Proteger todas las acciones de escritura con CSRF.
- [ ] Usar POST para logout y eliminaciones.
- [ ] Evitar enumeración de cuentas.
- [ ] Evitar incluir contraseñas o hashes en DTO y ViewModels.
- [ ] Validar archivos PDF en servidor.
- [ ] Revisar límites de subida y errores seguros.
- [ ] Revisar cookies de producción.

### Despliegue

- [ ] Empaquetar aplicación, plantillas y recursos en un solo JAR.
- [ ] Verificar variables de entorno.
- [ ] Ejecutar migraciones de base de datos necesarias.
- [ ] Probar el JAR contra MariaDB.
- [ ] Verificar HTTPS y cookies seguras.
- [ ] Preparar procedimiento de rollback.

## 8. Estrategia de pruebas por módulo

Cada módulo se considera terminado cuando incluye:

1. Pruebas unitarias del dominio.
2. Pruebas del caso de uso.
3. Pruebas de persistencia relevantes.
4. Pruebas MVC de lectura.
5. Pruebas MVC de formularios.
6. Pruebas de autorización por rol.
7. Comparación visual con la pantalla anterior.

Ejemplo de prueba MVC:

```java
mockMvc.perform(get("/materias")
        .with(user(student)))
    .andExpect(status().isOk())
    .andExpect(view().name("subjects/list"))
    .andExpect(model().attributeExists("page"))
    .andExpect(content().string(containsString("Bases de Datos")));
```

## 9. Orden recomendado de entregables

### Entregable 1 — Base navegable

- Layout Thymeleaf.
- Recursos visuales.
- Login por sesión.
- Registro y verificación.
- Página de inicio mínima.

### Entregable 2 — Patrón académico

- Dominio inicial.
- Repositorios JDBC.
- Materias completamente migradas.
- Ofertas académicas básicas.

### Entregable 3 — Administración

- Profesores.
- Usuarios.
- Facultades y grupos.
- Configuración.
- Perfil.

### Entregable 4 — Comunicación

- Notificaciones.
- Contadores y fragments.

### Entregable 5 — Calendario

- Notas personales.
- Calendario mensual.
- Importación PDF.
- Revisión y publicación de horarios.

### Entregable 6 — Retiro del legado

- Aislamiento definitivo o eliminación de `legacy/`.
- Eliminación de `/bootstrap`.
- Revisión completa de seguridad.
- Preparación de despliegue.

## 10. Definición global de terminado

La reconstrucción estará terminada cuando:

- [ ] Todas las páginas principales sean generadas por Thymeleaf.
- [ ] El backend entregue HTML con los datos ya renderizados.
- [ ] No exista una base de datos global en el navegador.
- [ ] No se utilice `/bootstrap` para cargar toda la aplicación.
- [ ] JavaScript no decida permisos ni reglas de negocio.
- [ ] Las validaciones importantes estén en dominio o casos de uso.
- [ ] Los permisos se comprueben en el servidor.
- [ ] La autenticación web utilice sesión segura.
- [ ] CSRF esté habilitado.
- [ ] El diseño visual actual se conserve razonablemente.
- [ ] Las páginas críticas tengan fallback funcional sin JavaScript.
- [ ] Todos los módulos tengan pruebas automatizadas.
- [ ] `./gradlew test` pase completamente.
- [ ] El proyecto pueda desplegarse como una sola aplicación Spring Boot.
- [ ] El código anterior esté claramente aislado o eliminado del árbol activo.

## 11. Próximo paso

Las **Fases 0 y 1 están completadas**. El próximo paso es comenzar la **Fase 2**:

1. Agregar Thymeleaf a `backend`.
2. Crear la base de `templates/` y `static/`.
3. Empezar a trasladar el layout visual desde `legacy/frontend/` sin recuperar su lógica cliente.
4. Servir una primera página HTML desde Spring.
5. Verificar el resultado contra las referencias de `docs/baseline/screenshots/`.
