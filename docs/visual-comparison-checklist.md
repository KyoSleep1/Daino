# Visual Comparison Checklist

The comparison was performed with temporary screenshots captured from commit `76c424b`. Those
files served only as migration references and were removed from the active tree after the
reconstruction was completed. They remain recoverable from Git history if a future audit needs
them.

The reconstruction intentionally preserves the blue Daino palette, Montserrat/Benne typography,
sidebar, top bar, card hierarchy, tables, badges, responsive breakpoints, and Spanish page copy.
The following structural comparison was completed on 2026-07-16:

| Baseline | Migrated route | Result |
|---|---|---|
| Login | `/login` | Preserved split authentication card, branding, fields, and recovery links |
| Student home | `/home` | Preserved role-specific summary cards and academic content hierarchy |
| Teacher home | `/home` | Preserved role-specific assignments and notification summary |
| Administrator home | `/home` | Preserved dashboard cards and administrator shortcuts |
| Teachers | `/teachers` | Preserved filters, cards, details, and edit affordances |
| Subjects | `/subjects` | Preserved filters, cards, details, and administrator actions |
| Calendar | `/calendar` | Preserved month grid and event colors; note editing is now an accessible HTML form |
| Notifications | `/notifications` | Preserved inbox hierarchy, unread emphasis, details, and creation form |
| Users | `/admin/users` | Preserved table, filters, badges, pagination, and edit/delete actions |
| Faculties | `/admin/faculties` | Preserved table hierarchy and active-state presentation |
| Settings | `/admin/settings` | Preserved registration toggle and administrator-only page |
| Profile | `/profile` | Preserved account and security sections |

Accepted differences:

- Data is rendered by Thymeleaf, so no skeleton-to-client-render transition occurs.
- Browser-native date and time inputs replace the legacy stateful picker.
- Destructive actions are normal POST forms with CSRF and optional visual confirmation.
- Schedule import and review use dedicated pages instead of client-generated modals.
- The application remains fully usable if JavaScript is unavailable; only theme, mobile sidebar,
  and confirmation polish are lost.
