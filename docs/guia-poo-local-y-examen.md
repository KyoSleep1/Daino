# Guía de Daino: POO, ejecución local y práctica para examen

## 1. Resumen rápido

Daino es una aplicación web Java 21 con Spring Boot, Spring MVC, Thymeleaf, JDBC y MariaDB.
La aplicación se ejecuta como un solo backend: las páginas HTML se generan en el servidor y los
archivos CSS/JavaScript viven en `src/main/resources/static`.

La base de POO sí está presente. El proyecto usa encapsulamiento, herencia, polimorfismo,
abstracción por interfaces, composición e inmutabilidad. Además, las reglas importantes se
validan en el dominio y no solamente en el HTML.

## 2. ¿Dónde se usa la POO?

### Encapsulamiento

Las clases de dominio guardan sus datos en atributos `private final` y exponen operaciones
controladas:

- `src/main/java/com/daino/app/user/domain/account/UserAccount.java` encapsula id, nombre,
  correo, hash y estado de la cuenta.
- `src/main/java/com/daino/app/academic/domain/subject/Subject.java` valida nombre, código,
  créditos y estado.
- `src/main/java/com/daino/app/user/domain/identity/FullName.java`,
  `InstitutionalEmail.java` y `StudentNumber.java` son objetos de valor que normalizan y validan
  datos.

No se cambia directamente `active`; se usan `activate()` y `deactivate()`. Esos métodos crean un
nuevo objeto válido, en lugar de dejar cualquier estado posible.

### Herencia y polimorfismo

`UserAccount` es una clase abstracta. Sus tipos concretos son:

- `Student`
- `Teacher`
- `Administrator`

Todos comparten identidad y estado, pero cada uno implementa `role()` y conserva su información
específica. Por eso una variable de tipo `UserAccount` puede contener un `Student`, un `Teacher` o
un `Administrator`, y el método correcto se resuelve polimórficamente.

Ejemplo: `JdbcUserRepository.map(...)` lee el rol de la base de datos y construye la subclase
correspondiente. `ProfileService` después usa `instanceof Student` o `instanceof Teacher` para
leer los datos propios de cada tipo.

### Abstracción e interfaces

Las reglas de negocio dependen de interfaces, no de SQL directamente:

- `UserRepository` tiene como implementación `JdbcUserRepository`.
- `AuthenticationRepository` tiene como implementación `JdbcAuthenticationRepository`.
- También existen `CalendarRepository`, `NotificationRepository`, `SubjectRepository`,
  `FacultyRepository` y repositorios de horarios.

Esto permite que los servicios trabajen con el contrato de un repositorio y que la implementación
JDBC pueda cambiarse o sustituirse en pruebas.

### Composición y separación de responsabilidades

La aplicación está organizada aproximadamente así:

```text
Controller -> ApplicationService -> Repository -> MariaDB
HTML form  -> Form object       -> Domain object
```

Por ejemplo, para editar un usuario:

1. `templates/users/form.html` muestra el formulario.
2. `UserForm` recibe y valida los campos HTTP.
3. `UserAdministrationController` recibe la petición.
4. `UserAdministrationService` aplica permisos y reglas de negocio.
5. `UserAdministrationRepository.UserData` transporta los datos.
6. `JdbcUserAdministrationRepository` ejecuta SQL parametrizado.
7. La información termina en `app_user` y, según el rol, en el perfil correspondiente.

Los `record` como `UserDetails`, `UserData`, `ProfileView`, `SubjectDetails` y las vistas del
calendario son objetos pequeños e inmutables para transportar datos.

## 3. Cómo correr el proyecto en local

### Requisitos

- JDK 21 o superior.
- MariaDB para ejecutar la aplicación completa.
- Git y una terminal.

La suite de pruebas usa H2 en memoria, así que `test` no necesita una base MariaDB externa.

### Configuración local

Desde PowerShell, en la raíz del proyecto:

```powershell
Copy-Item .env.example .env
```

Edita `.env` y usa los datos de tu MariaDB local, por ejemplo:

```text
DB_HOST=localhost
DB_PORT=3306
DB_NAME=Daino
DB_USER=daino
DB_PASSWORD=tu_password_local
APP_PORT=8082
SESSION_TIMEOUT=30m
APP_MAIL_ENABLED=false
```

Crea la base y aplica `src/main/resources/schema.sql` con el cliente de MariaDB. Para una base
local desechable también se puede cargar `src/main/resources/data.sql`, pero ese archivo contiene
cuentas demo y no debe cargarse en una instalación real.

### Comandos

```powershell
.\gradlew.bat test
.\gradlew.bat bootRun
```

Después abre:

```text
http://localhost:8082/login
```

Si solo quieres comprobar el proyecto sin levantar MariaDB, ejecuta:

```powershell
.\gradlew.bat test
```

El comando validado en esta revisión terminó correctamente: 68 pruebas, 0 fallos y 0 errores.

## 4. Ejemplo de cambio para el examen: agregar una variable a User

En este proyecto el nombre técnico no es `User`, sino `UserAccount`. Antes de editar hay que
decidir si la variable pertenece a todos los usuarios o solamente a un tipo.

### Caso A: variable común, por ejemplo `phone`

Hay que seguir el dato desde la base de datos hasta la pantalla:

1. **Base de datos.** Agregar la columna a `app_user` mediante una migración nueva en `migrations/`.
2. **Dominio.** En `UserAccount`, agregar `private final String phone`, validarlo en el constructor
   y exponer `phone()`. Como el objeto es inmutable, actualizar los constructores de
   `Student`, `Teacher` y `Administrator`, además de `withActive(...)`, para conservar el valor.
3. **Lectura JDBC.** Agregar `u.phone` al `SELECT` de `JdbcUserRepository` y leerlo en `map(...)`.
4. **Administración.** Agregar el campo a `UserAdministrationRepository.UserDetails` y `UserData`,
   y a los `INSERT`/`UPDATE` de `JdbcUserAdministrationRepository`.
5. **Formulario.** Agregar el atributo, getter/setter y conversión `from(...)` en `UserForm`.
6. **Servicio y controlador.** Pasar `phone` por `UserAdministrationService` y por las llamadas
   de `UserAdministrationController`.
7. **HTML.** En `templates/users/form.html`, agregar un `<input th:field="*{phone}">`. Para
   mostrarlo, usar `th:text="${user.phone()}"` o el nombre del DTO que corresponda.
8. **Perfil.** Si también se mostrará en Mi cuenta, agregarlo a `ProfileView`, a
   `ProfileService.toView(...)` y a `templates/profile/index.html`.
9. **Pruebas.** Crear una prueba de dominio, una de repositorio y una MVC que confirme que el
   valor se guarda, se lee y se muestra.

El recorrido para explicarlo oralmente sería:

```text
input HTML -> UserForm -> Controller -> Service -> Repository -> app_user.phone
                                      <- map(...) <- SELECT u.phone
```

### Caso B: variable solo de alumnos o profesores

Si la variable es `studentNumber`, `facultyName` o `term`, va en `Student` y normalmente en
`student_profile`. Si es `academicArea`, va en `Teacher` y `teacher_profile`. No conviene agregar
datos específicos de un profesor a `UserAccount`, porque contaminaría el objeto base con campos que
los alumnos y administradores no utilizan.

### Otros cambios típicos

- **Agregar una ruta:** controlador, servicio si hay reglas, repositorio si hay datos, plantilla y
  prueba MVC.
- **Agregar un rol:** `UserRole`, textos de la interfaz, `DainoUserDetailsService`, reglas de
  `SecurityConfig` y validaciones de los servicios.
- **Agregar un campo a una materia:** `Subject`, `SubjectRepository`, SQL de lectura/escritura,
  `SubjectForm`, controlador, plantilla y pruebas.
- **Cambiar una regla:** localizar primero el servicio o el objeto de dominio; no dejar la regla
  únicamente en JavaScript o en el formulario, porque una petición HTTP puede saltarse el navegador.

## 5. Casos tipo examen para practicar

Intenta resolver cada caso sin copiar una solución completa. En todos los casos debes seguir el
dato desde la pantalla hasta la base de datos, validar en el dominio o servicio y agregar pruebas.

### Caso 1: agregar teléfono a todos los usuarios

**Enunciado:** El profesor pide agregar el campo `phone` a cada usuario. Debe aparecer al crear y
editar usuarios y también en Mi cuenta.

**Condiciones:**

- Es opcional, pero si se captura debe tener entre 10 y 15 dígitos.
- Debe conservarse al activar o desactivar la cuenta.
- No se debe guardar con espacios ni guiones.

**Pistas:** empieza en `UserAccount`, revisa sus tres subclases, después sigue
`JdbcUserRepository`, `UserForm`, `UserAdministrationRepository` y `ProfileView`.

**Terminado cuando:** se puede guardar, editar, leer y mostrar el teléfono; una prueba confirma
que un formato inválido se rechaza.

### Caso 2: agregar fecha de nacimiento solo a alumnos

**Enunciado:** Agregar `birthDate` únicamente al tipo `Student`. El administrador debe capturarlo
al crear o editar alumnos y debe aparecer en el perfil del alumno.

**Condiciones:**

- Es obligatorio.
- La fecha no puede estar en el futuro.
- Profesores y administradores no deben recibir ese campo.

**Pistas:** el dato específico debe vivir en `Student` y en `student_profile`, no en
`UserAccount`. Revisa cómo `JdbcUserRepository.map(...)` decide qué subclase construir.

**Terminado cuando:** un usuario de tipo alumno conserva la fecha después de recargar la página y
los otros roles siguen funcionando sin pedirla.

### Caso 3: agregar horario de atención a profesores

**Enunciado:** El profesor pide un campo `officeHours` para su perfil público.

**Condiciones:**

- Es opcional y máximo tiene 120 caracteres.
- Solo un profesor puede modificar su propio perfil; el administrador puede modificar cualquiera.
- Los alumnos solo pueden visualizarlo.

**Pistas:** revisa `Teacher`, `TeacherProfileForm`, `TeacherWebController`,
`TeacherApplicationService` y `JdbcTeacherRepository`.

**Terminado cuando:** el propietario y el administrador pueden guardarlo, un alumno puede leerlo
y una prueba verifica que un profesor no edita el perfil de otro.

### Caso 4: agregar prioridad a las notas del calendario

**Enunciado:** Cada nota personal debe tener prioridad `LOW`, `MEDIUM` o `HIGH` y la lista debe
mostrarla.

**Condiciones:**

- El valor por defecto es `MEDIUM`.
- Solo el dueño de la nota puede crearla, cambiarla o eliminarla.
- La prioridad debe ser un `enum`, no un texto libre en toda la aplicación.

**Pistas:** localiza `NoteForm`, `CalendarApplicationService`, `CalendarRepository` y la tabla
`user_note`. Decide dónde validar el `enum` y cómo mapearlo a SQL.

**Terminado cuando:** las tres prioridades se muestran correctamente y una prueba comprueba que
la nota de un usuario no aparece en la lista de otro.

### Caso 5: agregar prerrequisito a una materia

**Enunciado:** Cada materia puede tener otra materia como prerrequisito. El administrador debe
seleccionarla al crear o editar.

**Condiciones:**

- El prerrequisito es opcional.
- Una materia no puede ser prerrequisito de sí misma.
- No se debe permitir una referencia a una materia inexistente.

**Pistas:** empieza por `Subject`, `SubjectForm`, `SubjectApplicationService` y
`SubjectRepository`. Luego agrega la relación en `schema.sql` y en las consultas JDBC.

**Terminado cuando:** el formulario carga las materias existentes, se rechazan referencias
inválidas y el detalle muestra el prerrequisito.

### Caso 6: agregar un nuevo rol COORDINATOR

**Enunciado:** El sistema tendrá un rol `COORDINATOR` que puede consultar profesores, materias y
horarios, pero no administrar usuarios ni facultades.

**Condiciones:**

- Debe existir en `UserRole` y en la restricción de la base de datos.
- Debe mostrarse con la etiqueta "Coordinador".
- Debe poder iniciar sesión y verse correctamente en la interfaz.

**Pistas:** revisa `UserRole`, `DainoUserDetailsService`, `SecurityConfig`, las plantillas que
comparan roles y las pruebas MVC de administración.

**Terminado cuando:** el nuevo rol puede entrar a sus vistas permitidas y recibe rechazo al entrar
a una vista exclusiva de administrador.

### Caso 7: agregar filtro de materias por créditos

**Enunciado:** En la lista de materias debe existir un filtro `minCredits` y `maxCredits`.

**Condiciones:**

- Ambos filtros son opcionales.
- El mínimo no puede ser mayor que el máximo.
- La paginación debe seguir funcionando con el filtro.

**Pistas:** revisa `SubjectQueryRepository.SubjectFilter`, `SubjectWebController`, la consulta
de `JdbcSubjectQueryRepository` y `templates/subjects/list.html`.

**Terminado cuando:** filtrar no rompe la URL, conserva los valores seleccionados y las pruebas
comprueban resultados con y sin límites.

### Caso 8: explicar un cambio completo en voz alta

**Enunciado:** El profesor te pide "agrega una variable y enséñame dónde se lee".

**Respuesta esperada:** explica el recorrido con este orden:

```text
Base de datos -> Repository -> Domain/DTO -> Service -> Controller -> Form/Template -> Prueba
```

Después indica si el campo es común o específico, dónde se valida, qué objeto lo transporta y qué
prueba demuestra que funciona.

## 6. Checklist para resolver cualquier ejercicio

- [ ] Definí si el dato pertenece a todos los usuarios o a una subclase.
- [ ] Modifiqué el esquema o agregué una migración.
- [ ] Modifiqué el objeto de dominio y su validación.
- [ ] Actualicé interfaces y repositorios JDBC.
- [ ] Actualicé servicios y controladores.
- [ ] Actualicé el formulario y la plantilla.
- [ ] Revisé constructores, métodos `withActive`, `update` o `restore`.
- [ ] Agregué pruebas de dominio, persistencia y pantalla.
- [ ] Ejecuté `./gradlew test` o `.\\gradlew.bat test`.
