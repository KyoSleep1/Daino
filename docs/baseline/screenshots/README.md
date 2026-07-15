# Referencias visuales de la línea base

Estas imágenes registran la apariencia del frontend anterior a la reconstrucción con Spring MVC y Thymeleaf.

- Fecha: 2026-07-14.
- Rama: `refactor`.
- Commit base: `76c424b`.
- Origen: `http://127.0.0.1:5173/?mockData=true`.
- Datos: mock locales, sin información de producción.
- Propósito: comparación visual durante las migraciones; no constituyen pruebas funcionales automatizadas.

## Archivos

| Archivo | Vista |
|---|---|
| `auth-login.png` | Inicio de sesión |
| `student-home.png` | Inicio del alumno |
| `teacher-home.png` | Inicio del profesor |
| `admin-home.png` | Inicio del administrador |
| `admin-teachers.png` | Profesores |
| `admin-subjects.png` | Materias |
| `admin-calendar.png` | Calendario |
| `admin-notifications.png` | Notificaciones |
| `admin-users.png` | Gestión de usuarios |
| `admin-faculties.png` | Facultades |
| `admin-settings.png` | Configuración general |
| `admin-profile.png` | Cuenta del administrador |

## Uso durante la migración

Para considerar una vista migrada:

1. Comparar estructura, jerarquía visual, espaciado, colores y controles principales con su captura.
2. Verificar el comportamiento para los roles aplicables.
3. Registrar intencionalmente cualquier diferencia aceptada en `PLANNER.md`.
4. No copiar reglas de negocio del JavaScript únicamente para reproducir una interacción visual.
