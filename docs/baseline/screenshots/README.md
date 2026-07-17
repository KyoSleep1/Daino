# Baseline Visual References

These images record the appearance of the frontend before the Spring MVC and Thymeleaf reconstruction.

- Date: 2026-07-14.
- Branch: `refactor`.
- Baseline commit: `76c424b`.
- Source: `http://127.0.0.1:5173/?mockData=true`.
- Data: local mock data with no production information.
- Purpose: visual comparison during migrations; these images are not automated functional tests.

## Files

| File | View |
|---|---|
| `auth-login.png` | Login |
| `student-home.png` | Student home |
| `teacher-home.png` | Teacher home |
| `admin-home.png` | Administrator home |
| `admin-teachers.png` | Teachers |
| `admin-subjects.png` | Subjects |
| `admin-calendar.png` | Calendar |
| `admin-notifications.png` | Notifications |
| `admin-users.png` | User management |
| `admin-faculties.png` | Faculties |
| `admin-settings.png` | General settings |
| `admin-profile.png` | Administrator account |

## Use During Migration

A view is considered migrated only after:

1. Comparing its structure, visual hierarchy, spacing, colors, and primary controls with the screenshot.
2. Verifying behavior for every applicable role.
3. Recording any intentionally accepted difference in `PLANNER.md`.
4. Avoiding copies of business rules from JavaScript solely to reproduce a visual interaction.
