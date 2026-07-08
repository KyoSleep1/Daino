# DAINO frontend

Static frontend entry points:

- `index.html`: document frame with HTML partial mount points.
- `css/styles.css`: CSS entry file. It only imports focused style modules.
- `js/app.js`: browser entry point for startup wiring.

Module responsibilities:

- `assets/`: static images and other binary assets.
- `partials/`: static HTML partials for auth, app shell, and overlays.
- `css/base/`: design tokens, theme variables, reset, and global base rules.
- `css/layout/`: page-level layouts such as auth screens, app shell, and responsive rules.
- `css/components/`: reusable controls and UI primitives such as buttons, filters, modals, tables, toasts, custom selects, and date pickers.
- `css/views/`: styles that belong to specific views.
- `css/utilities/`: cross-cutting utility styles.
- `js/data/`: mock data and in-memory session state for the prototype.
- `js/core/`: partial loading, shared helpers, navigation shell, render dispatcher, and global action routing.
- `js/auth/`: login, registration, password recovery, verification, and auth screen routing.
- `js/views/`: one module per rendered app view.
- `js/ui/`: reusable UI systems such as modals, custom select, date picker, global search, and theme handling.

The app is still framework-free, but HTML partials are loaded with `fetch`, so open it through a static web server instead of `file://`.

Run locally:

```sh
node dev-server.js
```

Then open `http://127.0.0.1:5173/`.
