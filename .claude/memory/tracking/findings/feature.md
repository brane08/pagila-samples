# Feature findings (FE-nnn)

## FE-001
(RV-006 status audit, low) Angular 22 upgrade is the only way to clear BG-012 (undici via @angular/build) and is not scheduled anywhere.
Status: FIXED 2026-11-30 (Angular/CDK/Material 22.3.0, CLI 22.3.0, TypeScript 6.0.3 via ng update; unused @ng-bootstrap/ng-bootstrap removed since its latest 21.0.0 peers Angular ^21; tsconfig `baseUrl` removed (TS 6 deprecation); typecheck + 31 unit specs + Playwright 77/77 pass; `npm audit` 0 vulnerabilities). Not done: optional migrations (Karma to Vitest, application builder); Sass `@import` deprecation warnings in src/styles.scss remain.
