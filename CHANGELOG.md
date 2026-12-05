# Changelog

Notable changes to Digital Banking System. This changelog records verified repository functionality; it is not a statement that the application is production-ready.

## [2.1.0] - Unreleased

### Changed

- Redesigned the Thymeleaf dashboard with desktop section navigation, mobile quick navigation, a clearer page hierarchy, and responsive banking service panels.
- Reworked dashboard colors, typography, spacing, forms, transaction table styling, and success/error notifications using local CSS design tokens.
- Added visible keyboard focus styles, reduced-motion support, and active-navigation and asynchronous busy states.
- Moved dashboard styles and JavaScript from the template into `static/css/dashboard.css` and `static/js/dashboard.js` while retaining the existing banking and AI API requests.

## [2.0.0] - 2026-12-01

### Changed

- Migrated banking operations from form-post MVC handlers to JSON REST endpoints while keeping the existing dashboard page available at `/`.
- Updated the dashboard to use JavaScript Fetch API requests and JSON responses for account creation, deposits, withdrawals, transfers, transaction history, and analytics.
- Introduced request and response DTOs, Jakarta validation for banking request bodies, and JSON error responses with HTTP status mapping.
- Documented the banking and AI REST endpoints with springdoc Swagger UI and OpenAPI.
- Set the Maven project version to `2.0.0`.

## [0.1.0] - 2026-11-27

### Added

- Account creation, deposits, PIN-verified withdrawals, account transfers, transaction statements, currency conversion, and balance/transfer analytics.
- Optional AI Banking Assistant integration using the OpenAI Responses API; banking functions work without `OPENAI_API_KEY`.
- PostgreSQL persistence using Spring Data JPA and transaction history indexes.
- Docker and Docker Compose configuration, plus a GitHub Actions workflow for test, build, Docker build, and Render deployment.
- BCrypt PIN storage, failed-attempt lockout, and an in-place startup conversion for supported legacy four-digit PINs.

### Changed

- Renamed domain models to `AccountEntity` and `TransactionEntity`.
- Added a redesigned responsive dashboard and project documentation.

### Limitations

- This is a learning project, not production banking software. It does not implement full user authentication or account ownership authorization.
- PINs remain four digits and therefore have low entropy; fixed currency conversion rates are configured in application code.
