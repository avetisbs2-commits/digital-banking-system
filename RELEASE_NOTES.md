# Digital Banking System

## v2.1.0 (unreleased)

**Status:** Prepared for release; no v2.1.0 tag or GitHub Release has been created.

### Dashboard updates

- Added a desktop navigation sidebar and a compact mobile navigation bar for dashboard sections.
- Reorganized the page around an overview, everyday banking services, transaction activity, analytics, and the assistant.
- Refreshed the visual system with consistent colors, typography, spacing, account service panels, form controls, transaction table styling, and success/error feedback.
- Added responsive layouts, keyboard focus indicators, reduced-motion handling, active navigation states, and busy states while banking requests are in progress.
- Moved dashboard CSS and JavaScript into static assets. Existing banking and AI endpoint requests remain in place.

## v2.0.0 (published 2026-12-01)

**Release:** v2.0.0, dated 2026-12-01

**Status:** Published as a GitHub Release on 2026-12-01.

Digital Banking System is a Java 17 and Spring Boot learning project for account and transaction workflows, backed by PostgreSQL and presented through a JavaScript-enabled dashboard.

### Highlights

- Migrated banking operations from MVC form submissions to JSON REST endpoints.
- Updated the existing dashboard to call the API with JavaScript Fetch and render JSON results.
- Added request/response DTOs, request validation, and JSON error responses with HTTP status codes.
- Added Swagger UI and OpenAPI documentation for the REST API.
- Kept account creation, deposits, PIN-verified withdrawals, transfers, transaction history, analytics, and currency conversion available through the dashboard and API.
- Kept the AI assistant as an optional integration with the OpenAI Responses API.

### API documentation

- Swagger UI: `/swagger-ui/index.html`
- OpenAPI specification: `/v3/api-docs`

### Runtime

The dashboard is available at `/`. Banking requests use JSON endpoints: `POST /api/accounts`, `POST /api/accounts/{accountNumber}/deposits`, `POST /api/accounts/{accountNumber}/withdrawals`, `POST /api/transfers`, `GET /api/accounts/{accountNumber}/transactions`, and `GET /api/analytics?currency=AMD`. The AI assistant uses `POST /api/ai/ask`.

The configured Render URL is https://digital-banking-system-49ak.onrender.com/.

### Notes and limitations

This is a learning and portfolio project, not production banking software. Account PINs are stored as BCrypt hashes, but they remain four-digit credentials with low entropy. The application does not provide full user authentication or account ownership authorization. Currency conversion rates are configured in code and are not fetched from a live provider. Do not use it to store real customer data or process real money.

The application can start without `OPENAI_API_KEY`; in that case banking features remain available and the AI endpoint reports that the assistant is unavailable.

### Verification

The release commit was verified with `mvn -B verify`. The suite reported 20 tests, with no failures, errors, or skipped tests.
