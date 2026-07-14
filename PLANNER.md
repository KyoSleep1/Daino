# Plan de reconstrucción de Daino

## 1. Objetivo

Reconstruir Daino como una aplicación web monolítica con Spring MVC y Thymeleaf, conservando en lo posible la apariencia, los estilos y la experiencia de las vistas actuales.

Al finalizar:

- Spring generará y devolverá el HTML de cada página.
- JavaScript se utilizará solamente para interacción visual y mejora progresiva.
- Las reglas de negocio, validaciones importantes y permisos vivirán en Java.
- El navegador dejará de mantener una base de datos global y de construir páginas completas con strings.
- La autenticación web utilizará sesión y cookies seguras, no JWT almacenado en `localStorage`.
- El dominio tendrá objetos con comportamiento, casos de uso y repositorios claramente separados.

## 2. Principios de la reconstrucción

1. **El backend es la autoridad.** El navegador nunca decide si una operación está permitida.
2. **El HTML se escribe en plantillas.** No se concatenarán strings HTML dentro de controladores o servicios Java.
3. **Las páginas deben funcionar sin JavaScript de negocio.** JavaScript podrá mejorar modales, menús, selectores o actualizaciones parciales.
4. **Las reglas se colocan según su responsabilidad.** No todas las validaciones pertenecen a una entidad.
5. **La migración se realizará por módulos verticales.** Cada módulo debe quedar funcional antes de continuar con el siguiente.
6. **Se conservará JDBC inicialmente.** No se mezclará la reconstrucción web con una migración completa a JPA.
7. **El diseño actual es la referencia visual.** Se reutilizarán las clases CSS y el marcado siempre que sea viable.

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

## 6. Estrategia de compatibilidad durante la migración

Para migrar un módulo a la vez:

- Los endpoints JSON existentes se moverán temporalmente bajo `/api/**`.
- El frontend antiguo podrá mantenerse temporalmente bajo `/legacy/`.
- El cliente antiguo se actualizará para consultar `/api/**`.
- La web nueva utilizará rutas MVC con nombres en español.
- La API temporal conservará JWT mientras la web nueva utilizará sesión.

Configuraciones de seguridad temporales:

```text
/api/**     -> JWT, stateless, respuestas JSON
/legacy/**  -> frontend anterior durante la transición
/**         -> sesión, CSRF, formularios y HTML
```

Cuando termine la migración se decidirá si la API sigue siendo necesaria. Si no tiene consumidores externos, se eliminará.

## 7. Fases de implementación

## Fase 0 — Asegurar la línea base

### Tareas

- [ ] Preservar la refactorización actualmente pendiente en Git.
- [ ] Crear una rama exclusiva para la reconstrucción.
- [ ] Confirmar que `./gradlew test` pasa antes de modificar arquitectura.
- [ ] Inventariar todas las pantallas actuales.
- [ ] Inventariar las acciones disponibles por rol.
- [ ] Registrar rutas JSON actuales y sus consumidores.
- [ ] Identificar reglas duplicadas entre Java y JavaScript.
- [ ] Conservar capturas o referencias visuales de las pantallas principales.

### Criterio de finalización

- Existe una referencia verificable del comportamiento y apariencia actuales.
- La suite inicial pasa.
- El trabajo pendiente anterior no se pierde ni se mezcla accidentalmente.

## Fase 1 — Base de Spring MVC y Thymeleaf

### Tareas

- [ ] Agregar `spring-boot-starter-thymeleaf`.
- [ ] Crear `templates/` y `static/`.
- [ ] Migrar CSS, logo, fuentes e iconos.
- [ ] Crear el layout principal.
- [ ] Convertir el sidebar en fragment Thymeleaf.
- [ ] Convertir la topbar en fragment Thymeleaf.
- [ ] Crear fragments para mensajes, errores y paginación.
- [ ] Crear páginas 403, 404 y 500.
- [ ] Configurar mensajes flash para operaciones exitosas o fallidas.
- [ ] Verificar que los recursos estáticos funcionen desde el JAR.

### Criterio de finalización

- Spring devuelve una página HTML de prueba con el layout y los estilos actuales.
- La página se visualiza correctamente sin cargar `page-loader.js`.

## Fase 2 — Separación temporal de API y web

### Tareas

- [ ] Colocar los controladores JSON bajo `/api/**`.
- [ ] Actualizar las pruebas de integración de la API.
- [ ] Actualizar temporalmente `api-client.js`.
- [ ] Servir el frontend antiguo bajo `/legacy/`.
- [ ] Crear una cadena de seguridad específica para `/api/**`.
- [ ] Crear una cadena de seguridad específica para la web MVC.
- [ ] Confirmar que la aplicación antigua continúa disponible durante la transición.

### Criterio de finalización

- La API JSON y la web MVC pueden coexistir sin colisión de rutas o autenticación.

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

## Fase 10 — Retirar la aplicación cliente anterior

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
- [ ] Eliminar el frontend `/legacy/`.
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

- Eliminación del frontend cliente anterior.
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

## 11. Próximo paso

Comenzar con la **Fase 0** y la **Fase 1**:

1. Preservar el estado actual del repositorio.
2. Crear la base de `templates/` y `static/`.
3. Agregar Thymeleaf.
4. Migrar el layout visual sin modificar todavía los módulos de negocio.
5. Crear una primera página HTML servida por Spring para validar la arquitectura.
