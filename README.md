# Digital Banking System 2.1.0

Java 17 / Spring Boot demo application for account operations, transfers, transaction history, analytics, and an optional OpenAI assistant. Version 2.0 introduced the JSON REST API used by the dashboard. Version 2.1.0 refreshes the dashboard with a responsive banking interface while keeping the existing API and banking workflows.

> This is a learning and portfolio project. It is not production banking software and must not be used to store real customer data or process real money.

## Architecture

The application is a layered Spring Boot monolith. The browser loads a Thymeleaf dashboard and uses JavaScript `fetch` to call REST endpoints. Controllers validate HTTP input and map requests to response DTOs; `BankService` owns banking rules; Spring Data JPA repositories persist entities in PostgreSQL.

```text
Browser
  ├── Thymeleaf dashboard (HTML/CSS)
  ├── JavaScript Fetch API ── JSON ──> WebController ──> BankService
  │                                              ├── AccountRepository ──┐
  │                                              └── TransactionRepository
  │                                                                     v
  │                                                                 PostgreSQL
  └── POST /api/ai/ask ──> AiController ──> AiService ──HTTPS──> OpenAI Responses API
```

The dashboard page itself is still rendered by Thymeleaf at `GET /`; banking actions use JSON REST endpoints. `AiController` remains a separate REST controller.

## Technologies

- Java 17 and Spring Boot 3.2.5
- Spring Web / Spring MVC, Spring Data JPA, Hibernate, Jakarta Bean Validation
- PostgreSQL and the PostgreSQL JDBC driver
- Thymeleaf for the dashboard HTML; browser JavaScript and Fetch API for JSON communication
- springdoc-openapi for Swagger UI and OpenAPI documentation
- Spring `RestClient` for the optional OpenAI Responses API integration
- Maven, Docker, Docker Compose, GitHub Actions, and Render

## Banking REST API

All banking request and response bodies below use JSON. Request DTO validation returns HTTP 400 with a JSON `message` when required fields, amounts, currency, or the four-digit PIN are invalid. PINs and PIN hashes are never included in success responses.

| Method | Endpoint | Description | Success |
|---|---|---|---|
| `POST` | `/api/accounts` | Create an account | `201 Created` |
| `POST` | `/api/accounts/{accountNumber}/deposits` | Deposit funds | `200 OK` |
| `POST` | `/api/accounts/{accountNumber}/withdrawals` | Withdraw after PIN verification | `200 OK` |
| `POST` | `/api/transfers` | Transfer funds between accounts | `200 OK` |
| `GET` | `/api/accounts/{accountNumber}/transactions` | Get account transaction history | `200 OK` |
| `GET` | `/api/analytics?currency=AMD` | Get total balance in a currency and transfer count | `200 OK` |

The existing AI endpoint remains available:

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/ai/ask` | Ask the optional AI assistant; returns answer text, `400` for an empty question, or `503` when the API key is missing. |

The dashboard is served at `GET /` as HTML.

### JSON examples

Create an account:

```http
POST /api/accounts
Content-Type: application/json
```

```json
{
  "ownerName": "Test User",
  "pinCode": "4826",
  "initialBalance": 100.00,
  "currency": "AMD"
}
```

Example response (`201`):

```json
{
  "accountNumber": "AM1234567890",
  "ownerName": "Test User",
  "balance": 100.00,
  "currency": "AMD",
  "message": "Account created successfully"
}
```

Deposit:

```http
POST /api/accounts/AM1234567890/deposits
Content-Type: application/json
```

```json
{ "amount": 25.00 }
```

Example response:

```json
{ "message": "Deposit completed successfully" }
```

Withdrawal:

```http
POST /api/accounts/AM1234567890/withdrawals
Content-Type: application/json
```

```json
{ "pinCode": "4826", "amount": 10.00 }
```

Transfer:

```http
POST /api/transfers
Content-Type: application/json
```

```json
{
  "senderNumber": "AM1234567890",
  "receiverNumber": "AM1234567891",
  "pinCode": "4826",
  "amount": 10.00
}
```

Statement response shape:

```json
{
  "accountNumber": "AM1234567890",
  "transactions": [
    {
      "transactionId": 1,
      "senderAccountNumber": null,
      "receiverAccountNumber": "AM1234567890",
      "amount": 25.00,
      "timestamp": "2026-12-01T10:15:30",
      "type": "DEPOSIT"
    }
  ]
}
```

Analytics response shape:

```json
{ "currency": "AMD", "totalBalance": 100.00, "transferCount": 3 }
```

Typical error statuses are `400 Bad Request` for invalid input/business rules, `401 Unauthorized` for failed PIN verification, `404 Not Found` for a missing account, and `409 Conflict` for insufficient funds. Error responses use `{ "message": "..." }`.

## API documentation

When the application is running:

- Swagger UI: [`/swagger-ui/index.html`](https://digital-banking-system-49ak.onrender.com/swagger-ui/index.html)
- OpenAPI JSON: [`/v3/api-docs`](https://digital-banking-system-49ak.onrender.com/v3/api-docs)

## Run locally

Prerequisites: Java 17, Maven 3.9+, and PostgreSQL 17 (or Docker Compose).

The default datasource expects a PostgreSQL database named `digital_bank_db` at `localhost:5432`, with username `postgres`. Configure `LOCAL_DB_PASSWORD` in the environment or an untracked root `.env` file. `OPENAI_API_KEY` is optional; without it banking endpoints remain available and the AI endpoint returns `503`.

Example `.env` entries (use your own local values; do not commit secrets):

```dotenv
LOCAL_DB_PASSWORD=your_local_postgres_password
OPENAI_API_KEY=your_openai_api_key
```

Start the app:

```bash
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080).

Run PostgreSQL and the app with Docker Compose by setting `DB_PASSWORD` and running:

```bash
docker compose up --build
```

Adminer can be included with `docker compose --profile tools up --build`.

### Configuration variables

| Variable | Purpose |
|---|---|
| `SPRING_DATASOURCE_URL` | Optional JDBC URL override |
| `SPRING_DATASOURCE_USERNAME` | Optional database username override |
| `SPRING_DATASOURCE_PASSWORD` | Optional database password override |
| `LOCAL_DB_PASSWORD` | Local password fallback |
| `DB_PASSWORD` | Docker Compose PostgreSQL password |
| `PORT` | HTTP port; defaults to 8080 |
| `OPENAI_API_KEY` | Optional AI assistant key |

The optional `.env` import uses Spring configuration. No API key or database password belongs in source control.

## Deployment

The configured Render deployment URL is [https://digital-banking-system-49ak.onrender.com/](https://digital-banking-system-49ak.onrender.com/). GitHub Actions triggers Render through `RENDER_DEPLOY_HOOK_URL` after successful test, build, and Docker build jobs on pushes to `main`.

## Data and security notes

- Accounts and transactions are persisted with Spring Data JPA. Hibernate uses `spring.jpa.hibernate.ddl-auto=update`; transaction history has sender/time and receiver/time indexes.
- Account PINs are stored as BCrypt hashes. Startup migration hashes legacy four-digit PINs in place and stops without exposing values if a stored value has an unsupported format. The four-digit PIN format has low entropy.
- Failed PIN attempts are counted and the PIN path is temporarily locked after repeated failures.
- The app does not implement full user authentication or account ownership authorization. It is not suitable for real customer data or financial transactions.
- Currency conversion rates are fixed in application code, not fetched from a live provider.

## CI

GitHub Actions runs a dedicated Test job with `mvn -B verify`, then a Build job, then Docker image build. The Render deploy job depends on those jobs succeeding. The Docker image is built but not pushed to a container registry.
