# Daino Reconstruction Plan

## 1. Objective

Rebuild Daino as a monolithic web application with Spring MVC and Thymeleaf. The current implementation is not a functional foundation for the new application, although its appearance, styles, and user experience should be preserved where practical.

When the reconstruction is complete:

- Spring will generate and return each page's HTML.
- JavaScript will be used only for visual interaction and progressive enhancement.
- Business rules, important validations, and permissions will live in Java.
- The browser will no longer maintain a global database or construct complete pages from strings.
- Web authentication will use sessions and secure cookies instead of a JWT stored in `localStorage`.
- The domain will contain behavioral objects, use cases, and clearly separated repositories.
- The previous code will remain isolated under `legacy/` and will be consulted only when necessary.
- Implementation code and technical documentation will be written in English. User-facing page copy remains in Spanish.

## 2. Reconstruction Principles

1. **The server application is authoritative.** The browser never decides whether an operation is allowed.
2. **HTML belongs in templates.** HTML strings will not be concatenated in Java controllers or services.
3. **Pages must work without business-oriented JavaScript.** JavaScript may enhance modals, menus, pickers, or partial updates.
4. **Rules belong with the responsible layer.** Not every validation belongs in an entity.
5. **Migration proceeds through vertical modules.** Each module must be functional before work starts on the next one.
6. **JDBC remains initially.** The web reconstruction will not be combined with a full migration to JPA.
7. **The current design is the visual reference.** Existing CSS classes and markup may be reused when practical.
8. **Existing code does not dictate the new architecture.** It may be consulted, but its structure and logic are not carried forward automatically.
9. **All legacy code must be isolated.** Any previous implementation retained in the repository belongs under `legacy/`.

## 3. Current State

The previous application flow is:

```text
GET /
  -> static index.html
  -> JavaScript loads partials and scripts
  -> JavaScript calls JSON endpoints and /bootstrap
  -> data is stored in the global DB object
  -> JavaScript filters and relates the data
  -> JavaScript generates HTML with strings and innerHTML
```

Main problems:

- The client knows and executes some application rules.
- Validation is duplicated between Java and JavaScript.
- `/bootstrap` sends large amounts of information for the client to relate.
- Java models are mostly containers with getters and setters.
- Services mix business rules, SQL, transactions, and mapping.
- The JWT is stored in `localStorage`, and CSRF is disabled.
- Registration verification does not correctly compare the submitted code.
- The password-recovery flow requires authentication even though it is presented as public.
- Interpolating data into HTML strings increases the risk of XSS.

The current application suite passes with:

```bash
./gradlew test
```

## 4. Target Architecture

### 4.1 Read Flow

```text
Browser
   -> GET /subjects?facultyId=1&page=1
   -> MVC controller
   -> Use case
   -> Repositories
   -> MariaDB
   -> ViewModel
   -> Thymeleaf template
   -> HTML
```

### 4.2 Write Flow

```text
HTML form
   -> POST /admin/subjects
   -> MVC controller validates the form format
   -> Use case coordinates the operation
   -> Domain protects its invariants
   -> Repository persists the changes
   -> Redirect to a GET route
```

The **POST -> Redirect -> GET** pattern will prevent duplicate submissions.

### 4.3 Proposed Java Packages

```text
src/main/java/com/daino/app
├── academic
│   ├── db/{catalog,subject}
│   ├── domain/{catalog,repository,subject}
│   ├── service/{catalog,subject}
│   └── web/{catalog,subject}
├── auth
│   ├── db
│   ├── domain
│   ├── service
│   └── web
├── calendar
│   ├── db
│   ├── domain
│   ├── service
│   └── web
├── notification
│   ├── db
│   ├── domain
│   ├── service
│   └── web
├── schedule
│   ├── db/{importing,schedule}
│   ├── domain/{aggregate,repository}
│   ├── service/{importing,management}
│   └── web/management
├── user
│   ├── db/{account,teacher}
│   ├── domain/{account,identity,repository}
│   ├── service/{account,teacher}
│   └── web/{account,teacher}
├── home
│   ├── db
│   ├── domain
│   ├── service
│   └── web
├── settings
│   ├── db
│   ├── domain
│   ├── service
│   └── web
├── shared
├── config
└── security
```

### 4.4 Proposed Web Resources

```text
src/main/resources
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

## 5. Responsibility Distribution

### Entities

Entities protect their state and expose intentional state changes.

Examples:

- `User.activate()` and `User.deactivate()`.
- `AcademicPeriod.contains(date)`.
- `OfficialSchedule.resolveWarning(...)`.
- `OfficialSchedule.assignOffering(...)`.
- `OfficialSchedule.publish(...)`.
- `OfficialSchedule.archive(...)`.

Public setters that can leave an object in an invalid state must not exist.

### Value Objects

Value objects validate, normalize, and represent a specific value.

Examples:

- `FullName`.
- `InstitutionalEmail`.
- `StudentNumber`.
- `SubjectCode`.
- `AcademicPeriodId`.
- `ScheduleStatus`.

### Domain Services

Domain services contain rules involving multiple entities that do not naturally belong to one entity.

Examples:

- Determine whether a group may receive a course offering.
- Match a block extracted from a PDF to a course offering.
- Create a faculty's initial group structure.

### Use Cases

Use cases coordinate a complete operation and its transaction.

Examples:

- `RegisterStudent`.
- `CreateSubject`.
- `AssignTeacherToOffering`.
- `UploadOfficialSchedule`.
- `PublishOfficialSchedule`.
- `CreateNotification`.

### Repositories

Repositories hide JDBC and the persistence schema.

```text
SubjectRepository
└── JdbcSubjectRepository

UserRepository
└── JdbcUserRepository

OfficialScheduleRepository
└── JdbcOfficialScheduleRepository
```

### MVC Controllers

MVC controllers only:

- Read HTTP parameters.
- Receive forms.
- Execute use cases.
- Add ViewModels to the `Model`.
- Select a template or redirect.

### ViewModels

ViewModels contain only the data required by one page. No object equivalent to the entire `/bootstrap` payload will be sent.

## 6. Reconstruction and Legacy Strategy

The application will not coexist with the previous implementation for an extended period. It will be rebuilt from the target architecture, and the old implementation will remain only as reference material.

Guidelines:

- Everything that currently exists may be discarded as a functional foundation.
- Only the visual design, assets, and flow references are actively preserved.
- Previous code is moved to `legacy/` when it remains useful for reference.
- The new implementation lives outside `legacy/` and is the only production implementation.
- Business logic from the old client is redesigned in Java rather than transferred.

Conceptual structure during the transition:

```text
/legacy/**  -> frozen previous implementation for reference
/src/**     -> new Spring Boot MVC application source
```

Rules for `legacy/`:

1. `legacy/` receives no new features.
2. `legacy/` does not define contracts or architecture for the new application.
3. `legacy/` is used only to extract design, user-facing copy, observable behavior, or rules that must be reinterpreted correctly.
4. Reused fragments are adapted to the new model; client logic is not copied.

## 7. Implementation Phases

## Phase 0 — Secure the Baseline

### Tasks

- [x] Preserve the refactoring work that was pending in Git.
- [x] Use the dedicated `refactor` branch selected by the project owner.
- [x] Confirm that `./gradlew test` passes before changing the architecture.
- [x] Inventory all existing screens.
- [x] Inventory the actions available to each role.
- [x] Record existing JSON routes and their consumers.
- [x] Identify rules duplicated between Java and JavaScript.
- [x] Preserve screenshots or visual references for the main screens during the migration.

### Completion Criteria

- [x] A verifiable reference of the previous appearance and behavior existed during reconstruction.
- [x] The initial test suite passes.
- [x] Previous pending work is neither lost nor accidentally mixed into the reconstruction.

### Recorded Result

Baseline date: **2026-07-14**.

| Item | Result |
|---|---|
| Working branch | `refactor`, explicitly selected for the reconstruction |
| Baseline commit | `76c424b` — `refactor: move to mvc` |
| Initial state | Clean working tree before this phase's artifacts were created |
| Test command | `./gradlew test` |
| Result | `BUILD SUCCESSFUL`; five tasks verified |
| Reference frontend | `http://127.0.0.1:5173/?mockData=true` |
| Visual data source | Local mock data; not production information |

### Screen Inventory

#### Public Authentication

The `legacy/frontend/partials/auth.html` partial contains eight visual states:

| Existing state | Purpose | Proposed MVC destination |
|---|---|---|
| `loading` | Transitional loading screen | Remove it or retain it only as a visual enhancement |
| `login` | Sign in | `GET /login` |
| `register` | Student registration | `GET /register` |
| `recover` | Recovery request | `GET /recover-password` |
| `recover-code` | Code entry | Part of the recovery flow |
| `recover-newpass` | New password | `GET /reset-password` |
| `verify` | Registration verification | `GET /verification` |
| `verified` | Account confirmation | Page or flash message after verification |

#### Authenticated Application

| Existing view | Student | Teacher | Administrator | Existing renderer |
|---|:---:|:---:|:---:|---|
| Home | Yes | Yes | Yes | `legacy/frontend/js/views/home.js` |
| Teachers | Yes | Yes | Yes | `legacy/frontend/js/views/teachers.js` |
| Subjects | Yes | Yes | Yes | `legacy/frontend/js/views/subjects.js` |
| Calendar | Yes | Yes | Yes | `legacy/frontend/js/views/calendar.js` |
| Notifications | Yes | Yes | Yes | `legacy/frontend/js/views/notifications.js` |
| Users | No | No | Yes | `legacy/frontend/js/views/users.js` |
| Faculties | No | No | Yes | `legacy/frontend/js/views/settings.js` |
| Settings | No | No | Yes | `legacy/frontend/js/views/settings.js` |
| My account | Yes | Yes | Yes | `legacy/frontend/js/views/profile.js` |
| Access denied | Depends on attempt | Depends on attempt | Depends on attempt | `legacy/frontend/js/views/status.js` |

### Actions by Role

| Area | Student | Teacher | Administrator |
|---|---|---|---|
| Home | View own schedule, teachers, subjects, and notices | View own groups, schedules, and notices | View statistics, schedules, and notices; open PDF upload |
| Teachers | List, filter, enable the “Mis profesores” view, and open details | List, filter, open details, and attempt to edit own profile | List, create, edit, assign offerings, and delete teachers |
| Subjects | List, filter, enable the “Mis materias” view, and open details | List, filter, open details, and attempt to edit assigned subjects | Subject CRUD and course-offering administration |
| Calendar | Navigate by month, view a published schedule, and manage own notes | Navigate by month, view visible schedules, and manage own notes | All previous actions plus PDF upload, review, resolution, publication, and archive |
| Notifications | List, change folder, open, and mark as read | Same as student | Same as student, plus create notifications and select recipients |
| Users | No access | No access | List, create, edit, change group, activate/deactivate, and delete |
| Faculties | No access | No access | List, create, edit, and delete |
| Settings | No access | No access | Enable or disable self-registration |
| My account | Edit name, change password/theme, and sign out | Same as student | Same as student |
| Shared functions | Search, pagination, sidebar, modals, theme, and sign out | Same as student | Same as student |

The existing action router is centralized in `legacy/frontend/js/core/actions.js`. Visual authorization is distributed between `legacy/frontend/js/core/shell.js` and `SESSION.role` conditions in each view.

### JSON Routes and Consumers

| Existing route group | Operations | Existing consumer | Migration note |
|---|---|---|---|
| `/auth/*` | Login, registration, verification, current session, and recovery | `legacy/frontend/js/auth/auth.js` through `DainoApi` | Replace with MVC forms and a session |
| `/bootstrap/catalog` | Initial public catalog | `initializeDainoData()` | Replace with login/registration-specific models |
| `/bootstrap` | Users, teachers, subjects, offerings, groups, schedules, notes, faculties, periods, settings, and notifications | Login, session restoration, and `refreshBootstrap()` | This global dependency must disappear |
| `/users/*` | CRUD, profile, password, and group | `legacy/frontend/js/views/users.js` and `profile.js` through `DainoApi` | Replace with MVC pages and forms |
| `/teachers/*` | List, filters, creation, editing, and deletion | `legacy/frontend/js/views/teachers.js` through `DainoApi` | The normal list currently comes primarily from `/bootstrap` |
| `/subjects/*` | List and subject CRUD | `legacy/frontend/js/views/subjects.js` through `DainoApi` | The normal list currently comes primarily from `/bootstrap` |
| `/course-offerings/*` | Query and CRUD | `legacy/frontend/js/views/subjects.js` and `teachers.js` | Convert to academic use cases |
| `/faculties/*` | List, groups, and CRUD | Registration and `legacy/frontend/js/views/settings.js` | Required catalog for forms and administration |
| `/academic-periods/*` | List, current period, and generation | No direct call from `api-client.js`; received through `/bootstrap` | Replace with focused queries and MVC administration |
| `/settings` | Read and change self-registration | `legacy/frontend/js/views/settings.js`; read through `/bootstrap` | Restrict page to administrators |
| `/notifications/*` | List, creation, counter, and reading | `legacy/frontend/js/views/notifications.js`; list through `/bootstrap` | Replace with a page and HTML fragments |
| `/calendar` | Aggregated notes and schedules | No direct call from `api-client.js`; received through `/bootstrap` | Replace with a monthly ViewModel |
| `/schedules/*` | Query, upload, review, publication, and archive | `legacy/frontend/js/views/calendar.js` through `DainoApi` | Migrate last because of its complexity |
| `/notes/*` | Personal-note CRUD | `legacy/frontend/js/views/calendar.js` through `DainoApi` | Backend already obtains the owner from the JWT session |
| `/system/health` and `/system/database` | Service and database status | No active consumer in `api-client.js` | Keep as technical endpoints; database status remains restricted |

The client's single access point is `legacy/frontend/js/data/api-client.js`. Its writes call focused routes and then rebuild or refresh parts of the global `DB` object.

### Duplicated Rules

| Rule | Client implementation | Server implementation | Target |
|---|---|---|---|
| `@upsin.edu.mx` email | `validateEmailUpsin()` and forms | `ValidationUtils.validateInstitutionalEmail()` | `InstitutionalEmail` value object |
| Numeric student number | Registration and user forms | `AuthService` and `UserService` | `StudentNumber` or registration policy |
| Full name and normalization | `validateName()` in multiple forms | `validateFullName()` and `normalizeName()` | `FullName` value object |
| Strong password | Repeated regex in registration and users | `validateStrongPassword()` | Java password policy; client only offers visual help |
| Password confirmation | Registration, recovery, users, and profile | `AuthService` and `UserService` | Form DTO and use case |
| Compatible faculty and group | Registration and users | `AuthService`, `UserService`, and `AcademicService` | Academic domain rule |
| Nonnegative credits | Numeric client inputs | `AcademicService.positiveOrZero()` | `Subject` invariant |
| Valid PDF file | Extension/MIME in calendar | `ScheduleService.validatePdfUpload()` | Server is authoritative; client keeps immediate feedback |
| Schedule visibility | Helpers based on `SESSION.role` | `ScheduleService.visibleSchedules()` | Authorized server query |
| Publication without pending issues | Buttons and visual state | `ScheduleService.publishSchedule()` | `OfficialSchedule` invariant/transition |
| Note ownership | Filters based on `SESSION.user.id` | `UserNoteService` | Server authorization and use case |
| Administrative access | Hidden navigation and buttons | `CurrentUser.requireAdmin()` | Spring Security plus application authorization |

### Inconsistencies to Resolve

1. `AuthService.startRegistration()` stores code `12345`, but `verifyRegistration()` does not compare the submitted code with `verification_code`. The current test accepts `98765` and accidentally documents the defect.
2. Recovery is presented as public, but `/auth/recover-password` is not publicly allowed and also requires `CurrentUser`.
3. The UI lets a teacher attempt to edit their own profile, but `TeacherController.update()` requires an administrator.
4. The UI lets a teacher attempt to edit an assigned subject, but `SubjectController.updateSubject()` requires an administrator.
5. `ValidationUtils.CAREERS` duplicates a catalog that already exists in the database as faculties.
6. Validation is coupled to HTTP because `ValidationUtils` throws `ApiException`; the new domain must use its own exceptions.
7. JavaScript interpolation does not consistently escape content; Thymeleaf must use `th:text` by default.

### Visual References

Temporary screenshots of the previous application were captured with mock data and used while
migrating each view. After the comparison was completed, the project owner requested their
removal because they were migration aids rather than production assets. The completed comparison
is recorded in `docs/visual-comparison-checklist.md`, and the original files remain recoverable
from Git history.

## Phase 1 — Isolate Legacy Code and Establish the Boundary

### Tasks

- [x] Create `legacy/` as the official container for the previous system.
- [x] Move the current client frontend and any reference-only artifacts into `legacy/`.
- [x] Document which pieces are preserved for their design and which are discarded as a functional foundation.
- [x] Explicitly identify reusable assets, styles, and visual fragments.
- [x] Confirm that all new production code lives outside `legacy/`.

### Completion Criteria

- [x] The previous system is clearly separated under `legacy/`.
- [x] There is no ambiguity between reference-only legacy code and new code.
- [x] The new implementation can proceed without a structural dependency on the previous project.

### Recorded Result

Execution date: **2026-07-15**.

| Item | Result |
|---|---|
| Legacy directory | `legacy/` was created as the official boundary for the previous system |
| Legacy frontend | `frontend/` was moved in full to `legacy/frontend/` |
| Local legacy documentation | `legacy/README.md` was added with usage rules |
| Build boundary | `build.gradle` no longer copies legacy frontend files into `static/` |
| Active production code | The only active reconstruction foundation remains outside `legacy/`, under the root Spring MVC project |

### Visual and Structural References to Reuse

Pieces retained as references for the new web application:

- Assets: `legacy/frontend/assets/logo.png` and `legacy/frontend/assets/daino-form-header.png`.
- Base styles: `legacy/frontend/css/styles.css`, `base/`, `layout/`, `components/`, `utilities/`, and `views/`.
- Markup fragments: `legacy/frontend/partials/app-shell.html`, `auth.html`, and `overlays.html`.

Pieces discarded as a functional foundation:

- All of `legacy/frontend/js/**`.
- Dynamic partial loading.
- `legacy/frontend/js/data/api-client.js`.
- `legacy/frontend/js/core/render.js`.
- The global `DB` object.

## Phase 2 — Spring MVC and Thymeleaf Foundation

### Tasks

- [x] Add `spring-boot-starter-thymeleaf`.
- [x] Create `templates/` and `static/`.
- [x] Migrate CSS, logo, fonts, and icons.
- [x] Create the main layout.
- [x] Convert the sidebar into a Thymeleaf fragment.
- [x] Convert the top bar into a Thymeleaf fragment.
- [x] Create fragments for messages, errors, and pagination.
- [x] Create 403, 404, and 500 pages.
- [x] Configure flash messages for successful and failed operations.
- [x] Verify that static resources work from the JAR.

### Completion Criteria

- [x] Spring returns a proof HTML page with the current layout and styles.
- [x] The page renders correctly without loading `page-loader.js`.

### Recorded Result

Execution date: **2026-07-15**.

| Item | Result |
|---|---|
| MVC dependency | Added `spring-boot-starter-thymeleaf` |
| Proof page | `GET /` renders `templates/home/preview.html` through Spring MVC |
| Layout | `templates/fragments/layout.html` composes the sidebar, top bar, messages, and content |
| Fragments | Sidebar, top bar, flash messages, pagination, and SVG icons are Thymeleaf fragments |
| Static resources | CSS and legacy assets were copied into `src/main/resources/static/` |
| Error pages | Added `403`, `404`, and `500` templates |
| Legacy JavaScript | The proof page does not load `page-loader.js`; it uses only `static/js/app-shell.js` to toggle the mobile sidebar |
| JAR verification | `./gradlew bootJar` packaged `BOOT-INF/classes/static/css/styles.css`, `BOOT-INF/classes/static/assets/logo.png`, and the Thymeleaf templates |

## Phase 3 — Web Authentication

### Target Routes

```text
GET  /login
POST /login
POST /logout

GET  /register
POST /register

GET  /verification
POST /verification

GET  /recover-password
POST /recover-password
GET  /reset-password
POST /reset-password
```

### Tasks

- [x] Implement session-based Spring Security authentication.
- [x] Create a `UserDetailsService` adapter or equivalent.
- [x] Create the login template while preserving the current design.
- [x] Create registration and verification forms.
- [x] Create a public password-recovery flow.
- [x] Enable CSRF for web forms.
- [x] Use POST for sign out.
- [x] Configure `HttpOnly`, `Secure`, and `SameSite` cookies for each environment.
- [x] Remove the `localStorage` token from the new web application.
- [x] Generate real verification codes.
- [x] Compare the submitted code with the stored code.
- [x] Validate code expiration and single use.
- [x] Avoid revealing whether an email address exists during recovery.
- [x] Add authentication, expiration, and permission tests.

### Completion Criteria

- [x] A user can register, verify an account, sign in, and sign out through HTML pages.
- [x] A user can recover a password without being authenticated.
- [x] Private routes redirect to `/login`.

### Recorded Result

Execution date: **2026-07-17**.

| Item | Result |
|---|---|
| Web security | Added a stateful Spring Security chain for MVC routes while retaining the isolated stateless JWT chain for legacy JSON routes |
| Session authentication | `DainoUserDetailsService` authenticates active database users; successful login creates a server session and redirects to `/` |
| HTML flow | Added Thymeleaf pages and forms for login, registration, verification, recovery, and password reset using the preserved authentication design |
| CSRF and logout | Web forms include CSRF protection and the application shell signs out only through `POST /logout` |
| Session cookie | `HttpOnly` and `SameSite=Lax` are enabled; `Secure` is environment-controlled locally and mandatory in `application-prod.properties` |
| Verification | Registration and recovery use random five-digit codes with configurable validity, exact comparison, atomic single-use consumption, and email delivery support |
| Recovery privacy | Existing and unknown institutional emails receive the same browser response; recovery remains public |
| Persistence | Added `password_recovery_request` to the active schema and `migrations/2026-07-16-web-auth.sql` for existing databases |
| Verification | `./gradlew test bootJar` passed 16 tests, including an embedded-server HTTP check for public login and private-route redirection |

## Phase 4 — Domain, Application, and Repository Pattern

This phase establishes the initial pattern, which is then repeated within each module.

### Tasks

- [x] Create domain exceptions independent of HTTP.
- [x] Implement `FullName`.
- [x] Implement `InstitutionalEmail`.
- [x] Implement `StudentNumber`.
- [x] Remove hard-coded catalog validation when the database is authoritative.
- [x] Define repository interfaces in the domain or application layer.
- [x] Move SQL into JDBC implementations.
- [x] Separate domain models from DTOs, forms, and ViewModels.
- [x] Remove unnecessary public setters.
- [x] Add invariant unit tests.
- [x] Determine whether to remove the currently unused JPA dependency.

### Completion Criteria

- [x] Registration/authentication and the first academic module follow the same architectural pattern.
- [x] The domain does not depend on Spring MVC, JDBC, or HTTP classes.

### Recorded Result

Execution date: **2026-07-17**.

| Item | Result |
|---|---|
| Domain | Uses one canonical class per entity; identity-bearing objects such as `Subject`, `ScheduleSlot`, and `ScheduleWarning` expose behavior through final classes |
| Inheritance | `UserAccount` is abstract; `Student`, `Teacher`, and `Administrator` inherit shared identity while owning only their respective profile state. `DomainException` remains the only other inheritance family. |
| Repository ports | Persistence contracts are separated from application services and implemented by module-owned JDBC adapters |
| JDBC adapters | All SQL lives under module `db` packages; no service imports `JdbcTemplate` or embeds SQL |
| Catalog authority | Removed the hard-coded career list and retained faculty/group validation against database-backed catalogs |
| Model boundaries | Removed compatibility `model` packages and duplicate class names; web forms remain under `web`, query projections have distinct names, and business objects live under `domain` |
| Mutability | Domain entities expose intentional transitions instead of public setters; records are limited to value objects and projections |
| Persistence dependency | Replaced the unused JPA starter with the JDBC starter |
| Verification | Domain invariant tests and the complete Gradle test/JAR build pass |

## Phase 5 — Home and Subjects

This is the first fully migrated vertical module.

### Target Routes

```text
GET  /home
GET  /subjects
GET  /subjects/{id}

GET  /admin/subjects/new
POST /admin/subjects

GET  /admin/subjects/{id}/edit
POST /admin/subjects/{id}

POST /admin/subjects/{id}/delete
```

### Home Tasks

- [x] Create a role-specific home ViewModel.
- [x] Calculate statistics through Java query use cases.
- [x] Render schedules, groups, teachers, subjects, and notices through Thymeleaf.
- [x] Preserve the current cards and styles.

### Subject Tasks

- [x] Create `Subject` as a domain entity.
- [x] Create `SubjectCode`.
- [x] Create `SubjectRepository` and `JdbcSubjectRepository`.
- [x] Create use cases to list, retrieve, create, edit, and delete.
- [x] Create a list ViewModel.
- [x] Implement faculty filtering through query parameters.
- [x] Implement the “Mis materias” view in the server application.
- [x] Implement server-side pagination.
- [x] Create subject details.
- [x] Display related offerings and teachers.
- [x] Create add and edit forms.
- [x] Display validation errors beside each field.
- [x] Enforce administrative permissions in Spring Security and use cases.
- [x] Preserve the modal through an HTML fragment or provide a detail-page fallback.

### Completion Criteria

- [x] The subjects screen does not use `/bootstrap`.
- [x] The screen does not construct cards with JavaScript.
- [x] Viewing the response source shows subjects already rendered.
- [x] The screen works without JavaScript except for optional visual enhancements.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Home | Replaced the proof page with role-specific administrator, teacher, and student dashboards backed by Java query use cases |
| Home content | Server-rendered metrics, schedules/groups, subjects, teachers, and notices reuse the existing card and widget styles |
| Subject use cases | Added list, retrieve, create, edit, and delete operations with administrator authorization inside both Spring Security and the application service |
| Subject queries | Added server-side search, faculty filtering, role-aware “Mis materias,” twelve-item pagination, details, offerings, and teacher projections |
| HTML flow | Added Thymeleaf list, detail fallback, create form, and edit form with field-level errors and CSRF-protected writes |
| Legacy JSON boundary | Moved the temporary subject JSON routes under `/api/subjects` so `/subjects` is exclusively the MVC page |
| JavaScript boundary | Subject HTML contains rendered data and does not load `/bootstrap`, `render.js`, or card-building JavaScript |
| Verification | Added MVC tests for rendered source, related teachers, filters, pagination, permissions, CRUD, and invalid forms; the full Gradle gate passes |

## Phase 6 — Teachers

### Tasks

- [x] Create a teacher entity or aggregate.
- [x] Separate the user, teacher profile, and academic assignments.
- [x] Create a JDBC repository.
- [x] Create server-side lists and filters.
- [x] Create teacher details.
- [x] Create profile editing.
- [x] Create course-offering assignment.
- [x] Enforce teacher-owner and administrator permissions.
- [x] Migrate existing modals to fragments or MVC pages.
- [x] Add role-specific tests.

### Completion Criteria

- [x] Teachers can be viewed and managed without academic state in JavaScript.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Domain | Added an immutable teacher aggregate that owns profile validation and intentional profile updates |
| Boundaries | User identity, teacher profile data, and academic assignment projections are separate objects |
| Persistence | Added a focused JDBC repository for profiles, assignments, list queries, details, and filter options |
| Lists | Added server-side search, faculty and subject filters, student “Mis profesores,” and pagination |
| Pages | Added Thymeleaf teacher cards, full profile/details, assigned groups, and an edit-page fallback for the previous modal |
| Assignments | Administrators can reassign a course offering from the teacher detail page using a CSRF-protected POST |
| Authorization | Teachers can edit only their own profile; administrators can edit any profile and assign offerings; students remain read-only |
| Legacy JSON boundary | Moved temporary teacher JSON routes under `/api/teachers` so `/teachers` is exclusively MVC |
| Verification | Added role-specific MVC and domain tests for rendered pages, filters, ownership, profile edits, assignments, and validation |

## Phase 7 — Users, Faculties, Settings, and Profile

### Users

- [x] List users with server-side pagination and filters.
- [x] Create users.
- [x] Edit users without allowing invalid role changes.
- [x] Activate and deactivate through domain behavior.
- [x] Delete users through a POST confirmation flow.
- [x] Prevent administrators from changing themselves unsafely.

### Faculties and Groups

- [x] Create, edit, and deactivate faculties.
- [x] Model group generation as a domain policy or service.
- [x] Validate faculty/group relationships.
- [x] Avoid duplicated catalogs in Java constants.

### Settings

- [x] Migrate the self-registration setting.
- [x] Create an application configuration object or service.
- [x] Restrict the page to administrators.

### Profile

- [x] Render the profile from Java.
- [x] Edit the name and other allowed data.
- [x] Change the password after verifying the current password.
- [x] Avoid exposing hashes or sensitive fields in ViewModels.

### Completion Criteria

- [x] All basic administration works through server-rendered HTML and forms.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Users | Added server-rendered filtering, pagination, creation, immutable-role editing, activation/deactivation, and POST deletion |
| User safety | Application authorization prevents administrators from editing or deleting their own account through user administration |
| Faculties | Added a behavioral faculty model, create/edit/deactivate forms, and a domain policy that generates exactly 45 initial groups |
| Academic integrity | Student updates validate the selected group against the database-backed faculty relationship; no Java career catalog is used |
| Settings | Added an application settings object, repository, administrator-only page, and CSRF-protected registration toggle |
| Profile | Added a password-free profile ViewModel, name editing, and password changes that verify the current hash before applying the domain password policy |
| Legacy JSON boundary | Moved temporary users, faculties, and settings JSON routes under `/api/**` so the canonical routes are MVC pages |
| Verification | Added administration MVC and domain tests for permissions, user lifecycle, role immutability, group generation, settings, profile privacy, and password verification |

## Phase 8 — Notifications

### Target Routes

```text
GET  /notifications
GET  /notifications/{id}
POST /notifications/{id}/read
POST /notifications/read-all

GET  /admin/notifications/new
POST /admin/notifications
```

### Tasks

- [x] Create a paginated query for the authenticated user's notifications.
- [x] Calculate the unread count in Java.
- [x] Create notification details and mark-as-read behavior.
- [x] Implement “mark all” through POST.
- [x] Create notifications for individual users, groups, or roles.
- [x] Validate recipients in the server application.
- [x] Update the badge through a full page or HTML fragment.
- [x] Add cross-user privacy tests.

### Completion Criteria

- [x] Users receive only notifications addressed to them.
- [x] The browser does not calculate recipients or permissions.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Inbox | Added a user-scoped, paginated JDBC query and server-rendered notification list and details pages |
| Privacy | Every detail and read query joins through `notification_recipient` and the authenticated user identifier |
| Read state | Individual and mark-all operations use CSRF-protected POST routes; GET details never mutates state |
| Badge | The shared MVC model obtains the unread count from Java for every authenticated page |
| Creation | Administrators can target all users, a role, faculty, group, or individual user through an HTML form |
| Recipients | Target types, values, active users, and non-empty recipient sets are resolved and validated in the server application |
| Legacy JSON boundary | Moved temporary notification JSON routes under `/api/notifications` |
| Verification | Added cross-user privacy, non-mutating GET, read-state, badge, role/group expansion, and administrator-permission tests |

## Phase 9 — Calendar, Notes, and Official Schedules

### Target Routes

```text
GET  /calendar?year=2026&month=7
GET  /calendar/day/{date}

POST /notes
POST /notes/{id}
POST /notes/{id}/delete

GET  /admin/schedules/upload
POST /admin/schedules/upload
GET  /admin/schedules/{id}/review
POST /admin/schedules/{id}/blocks/{slotId}
POST /admin/schedules/{id}/warnings/{warningId}/resolve
POST /admin/schedules/{id}/publish
POST /admin/schedules/{id}/archive
```

### Schedule Domain

- [x] Replace `String` states with `ScheduleStatus`.
- [x] Encapsulate slots and warnings inside `OfficialSchedule`.
- [x] Implement `hasPendingReview()`.
- [x] Implement `resolveWarning(...)`.
- [x] Implement `assignOffering(...)`.
- [x] Implement `publish(...)`.
- [x] Implement `archive(...)`.
- [x] Prevent the domain from publishing incomplete schedules.
- [x] Separate PDF parsing, matching, and persistence.

### Calendar View

- [x] Generate the month in Java.
- [x] Navigate by year and month with query parameters.
- [x] Render notes and schedules visible to the user.
- [x] Create and edit notes through forms.
- [x] Keep day details in a fragment or page.
- [x] Keep the visual date/time picker as an optional enhancement.

### PDF Import

- [x] Keep multipart upload.
- [x] Validate file type, size, and name.
- [x] Detect periods, faculties, and groups.
- [x] Create schedule drafts.
- [x] Display warnings through HTML.
- [x] Allow users to resolve matches.
- [x] Publish only when allowed by the domain.
- [x] Add parser and publication-flow tests.

### Completion Criteria

- [x] The calendar and schedules work without global client state.
- [x] Publication rules are protected by the domain.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Schedule domain | Added `ScheduleStatus` and an aggregate that owns blocks, warnings, review state, publication, and archival transitions |
| Publication guard | An empty, unmatched, or unresolved draft is rejected by the domain before persistence is updated |
| Calendar | Added a Java-generated Monday-to-Sunday month grid with query navigation and a dedicated day page |
| Visibility | Notes are owner-scoped; published schedule blocks are selected by student group, teacher assignment, or administrator role |
| Notes | Added CSRF-protected create, edit, and delete forms with server-side validation and cross-user 404 behavior |
| PDF import | Kept multipart parsing, extracted block matching, validated extension, size, filename, and PDF signature, and created reviewable drafts |
| Review UI | Added server-rendered import, warning resolution, offering assignment, publication, and archival pages |
| Legacy JSON boundary | Moved temporary calendar, schedule, and note JSON routes under `/api` |
| Verification | Added aggregate transition, parser, calendar MVC, privacy, CSRF, upload validation, and publication-flow tests; `test` and `bootJar` pass |

## Phase 10 — Final Legacy Cleanup

### Tasks

- [x] Remove `BootstrapController` when it has no consumers.
- [x] Remove the global `DB` object.
- [x] Remove `api-client.js` from the web application.
- [x] Remove `render.js`.
- [x] Remove replaced `views/*.js` modules.
- [x] Remove browser mock data.
- [x] Remove dynamic loading of partials and scripts.
- [x] Remove JWT support if an external API is no longer required.
- [x] Remove CORS if everything is served from the same origin.
- [x] Decide whether `legacy/` belongs only in Git history or remains in the repository.
- [x] Remove `legacy/` from the active tree if it no longer provides value.
- [x] Simplify the Gradle process to use `templates/` and `static/` directly.

### JavaScript That May Remain

- [x] Light/dark theme remains as a visual-only preference.
- [x] Mobile sidebar remains as a visual-only interaction.
- [x] No runtime modal behavior remains because the MVC pages do not use modals.
- [x] Date and time use native visual controls without business rules.
- [x] Visual confirmations remain for destructive forms.
- [x] No HTMX or `fetch` requests remain; all application requests are normal HTML navigation or forms.

### Completion Criteria

- [x] No JavaScript file contains business rules, authorization, or academic relationships.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Legacy tree | Removed `legacy/` from the working tree; its history remains available through Git |
| Browser runtime | Removed the global database, mock data, API facade, renderer, dynamic partial loader, and view modules |
| JSON surface | Removed `BootstrapController` and the remaining REST controllers and DTOs after their MVC replacements were complete |
| Authentication | Removed JWT issuance/filtering and consolidated security into one CSRF-protected session chain |
| Origin policy | Removed CORS configuration because templates, assets, and writes are served from the same application origin |
| Remaining JavaScript | `app-shell.js` only controls the theme, mobile sidebar, and optional destructive-action confirmation |
| Build | Gradle packages `src/main/resources/templates` and `static` directly; obsolete JSON serialization dependencies were removed |
| Verification | Added route-removal, classpath-resource, and visual-only JavaScript tests |

## Phase 11 — Quality, Security, and Deployment

### Tests

- [x] Unit tests for value objects.
- [x] Unit tests for entities and transitions.
- [x] Use-case tests.
- [x] JDBC repository tests.
- [x] MVC tests with `MockMvc`.
- [x] Invalid-form tests.
- [x] Role-permission tests.
- [x] Session and CSRF tests.
- [x] PDF-import tests.
- [x] Visual tests or a comparison checklist against the previous views.

### Security

- [x] Verify Thymeleaf escaping with `th:text`.
- [x] Avoid `th:utext` unless content has already been sanitized.
- [x] Protect every write action with CSRF.
- [x] Use POST for sign out and deletion.
- [x] Avoid account enumeration.
- [x] Never include passwords or hashes in DTOs and ViewModels.
- [x] Validate PDF files on the server.
- [x] Review upload limits and safe errors.
- [x] Review production cookies.

### Deployment

- [x] Package the application, templates, and resources in one JAR.
- [x] Verify environment variables.
- [x] Run required database migrations.
- [x] Test the JAR against MariaDB.
- [x] Verify HTTPS and secure cookies.
- [x] Prepare a rollback procedure.

### Recorded Result

Execution date: **2026-07-16**.

| Item | Result |
|---|---|
| Test layers | Added direct application-service and JDBC-adapter tests on top of value-object, aggregate, MVC, invalid-form, permission, session, CSRF, and PDF tests |
| Escaping | Added an executable script-injection check and a template scan that rejects `th:utext` |
| Writes | Verified representative public, profile, academic, administrative, notification, calendar, and schedule writes reject requests without CSRF |
| Privacy | Verified owner-scoped JDBC queries, generic recovery responses, and rendered pages that never contain stored password hashes |
| Uploads | Limited multipart requests to 15 MB files and 16 MB requests; PDF extension, signature, parser, and safe-error behavior are tested |
| Visual review | Completed `docs/visual-comparison-checklist.md` using the temporary legacy screenshots; those source images were removed after migration |
| Deployment | Added `DEPLOYMENT.md`, a complete environment matrix, migration order, HTTPS guidance, smoke checks, backup, and rollback steps |
| MariaDB | Initialized MariaDB 11.8.8, applied `schema.sql`, test fixtures, and every versioned migration, then started the packaged production-profile JAR against it |
| JAR smoke test | `/login` returned 200 with CSRF, `/home` redirected to login, CSS returned 200, and the JAR contained 35 templates plus 34 static entries |
| Cookies | The production-profile HTTP response emitted `JSESSIONID` with `Secure`, `HttpOnly`, and `SameSite=Lax`; forwarded HTTPS headers are enabled |

## 8. Per-Module Test Strategy

A module is complete only when it includes:

1. Domain unit tests.
2. Use-case tests.
3. Relevant persistence tests.
4. MVC read tests.
5. MVC form tests.
6. Role-authorization tests.
7. Visual comparison with the previous screen.

Example MVC test; the assertion intentionally uses Spanish because page copy remains in Spanish:

```java
mockMvc.perform(get("/subjects")
        .with(user(student)))
    .andExpect(status().isOk())
    .andExpect(view().name("subjects/list"))
    .andExpect(model().attributeExists("page"))
    .andExpect(content().string(containsString("Bases de Datos")));
```

## 9. Recommended Delivery Order

### Deliverable 1 — Navigable Foundation

- Thymeleaf layout.
- Visual resources.
- Session-based login.
- Registration and verification.
- Minimal home page.

### Deliverable 2 — Academic Pattern

- Initial domain.
- JDBC repositories.
- Fully migrated subjects.
- Basic course offerings.

### Deliverable 3 — Administration

- Teachers.
- Users.
- Faculties and groups.
- Settings.
- Profile.

### Deliverable 4 — Communication

- Notifications.
- Counters and fragments.

### Deliverable 5 — Calendar

- Personal notes.
- Monthly calendar.
- PDF import.
- Schedule review and publication.

### Deliverable 6 — Legacy Retirement

- Definitive isolation or removal of `legacy/`.
- Removal of `/bootstrap`.
- Complete security review.
- Deployment preparation.

## 10. Global Definition of Done

The reconstruction is complete when:

- [x] Thymeleaf generates every main page.
- [x] The server application returns HTML with data already rendered.
- [x] No global database exists in the browser.
- [x] `/bootstrap` is not used to load the entire application.
- [x] JavaScript does not decide permissions or business rules.
- [x] Important validations live in the domain or use cases.
- [x] Permissions are checked on the server.
- [x] Web authentication uses a secure session.
- [x] CSRF is enabled.
- [x] The current visual design is reasonably preserved.
- [x] Critical pages have a functional fallback without JavaScript.
- [x] Every module has automated tests.
- [x] `./gradlew test` passes completely.
- [x] The project can be deployed as a single Spring Boot application.
- [x] Previous code is clearly isolated or removed from the active tree.
- [x] Implementation code and technical documentation are in English; Spanish is limited to intentional user-facing copy and Spanish source data.

## 11. Current Reverification

Reverification date: **2026-08-02**.

| Item | Result |
|---|---|
| Branch and baseline | Audited clean commit `a9c8d3d` on `refactor` before applying the verification-artifact repair |
| Full Gradle gate | `./gradlew clean test bootJar --rerun-tasks` completed successfully |
| Automated tests | 55 tests, 0 failures, 0 errors, and 0 skipped across 17 test suites, including a regression check for the visual comparison checklist |
| Packaged web resources | The executable JAR contains all 35 Thymeleaf templates and all 26 static files |
| Browser boundary | No REST controller, JWT, CORS configuration, `/bootstrap` consumer, `fetch`, `XMLHttpRequest`, global `DB`, `render.js`, or `page-loader.js` remains in production code |
| Remaining JavaScript | `app-shell.js` remains limited to theme preference, mobile sidebar state, and optional destructive-action confirmation |
| Visual evidence | Kept the completed comparison checklist and removed the temporary screenshots from the active tree at the project owner's request |
| MariaDB migration smoke test | MariaDB 11.8.8 accepted `schema.sql`, the test fixture, and every versioned migration in filename order |
| Production JAR smoke test | With Java 21 and the `prod` profile, `/login` returned 200 with a CSRF field, `/home` redirected to `/login`, and `/css/styles.css` returned 200 |
| Production cookie | `JSESSIONID` was emitted with `Secure`, `HttpOnly`, and `SameSite=Lax` when the forwarded scheme was HTTPS |
| Runtime documentation | `DEPLOYMENT.md` now states the Java 21 runtime prerequisite explicitly after a Java 17 launch was correctly rejected |

## 12. Next Step

**Phases 0 through 11 are complete.** The reconstruction is ready for a release candidate:

1. Review the phase commits and the completed definition of done.
2. Supply production database and mail secrets through the deployment environment.
3. Follow `DEPLOYMENT.md` to back up, migrate, deploy, smoke test, and roll back if needed.
