# payment-ms

Task 26 Payment service on Java 21 and Spring Boot 3.5. The app records a payment in its own PostgreSQL database after Account validates the caller and returns the account’s status and currency.

## Run with Docker

Start [account-ms](https://github.com/abbtechacademytasks/account-ms) first. Run the following command in this repository:

```sh
docker compose up --build -d
```

- [Payment Swagger UI](http://localhost:8082/swagger-ui.html)
- [Account Swagger UI](http://localhost:8081/swagger-ui.html)
- Payment PostgreSQL listens on host port 5433. Its database is `paymentdb`.
- Inside Docker, Payment reaches Account at `http://host.docker.internal:8081`. Override this with `ACCOUNT_SERVICE_URL` if needed. Local Java runs default to `http://localhost:8081`.

For local testing, log in at Account with `ana@example.test` (USER) or `admin@example.test` (ADMIN). Both use the demo password `Task26Demo123!`. In Payment Swagger, paste the returned access token into **Authorize**.

Send a test payment to `POST /api/payments`:

```json
{
  "accountNumber": "AZ0000000000000001",
  "amount": 12.50,
  "currency": "AZN",
  "description": "Task 26 demo"
}
```

The successful response is `201` with status `COMPLETED`. Read it with `GET /api/payments/{id}` or list payments with `GET /api/payments?accountNumber=AZ0000000000000001`. Both reads check access to the account through Feign.

## Feign and persistence

`AccountClientConfig` applies only to `AccountClient`. The interceptor forwards the incoming Bearer header and the same `X-Request-Id`. When necessary, the request filter generates a UUID and uses it for both logs and the outbound request. Connection and read timeouts are 3 seconds. BASIC logs show the request and status without printing headers and bodies.

`AccountErrorDecoder` maps 401, 403 and 404 to the matching Payment exceptions and preserves short, readable upstream messages. Account server errors and connection failures produce 503. Both APIs use `status`, `message`, `timestamp` and `path`.

Flyway creates the schema. The `data.sql` fixture inserts 20 demo payments using the Account demo IDs. `PAYMENT_DB_URL`, `PAYMENT_DB_USER` and `PAYMENT_DB_PASSWORD` configure the connection. Compose uses local development defaults.

Set `PAYMENT_DATA_VOLUME` to use a separate named PostgreSQL volume for a fresh demo.

## Verification

```powershell
.\gradlew.bat check bootJar
.\scripts\verify-task26.ps1 -AccountProject ..\account-ms
```

The Gradle suite includes decoder unit tests and a WireMock integration test for the real Feign client. The PowerShell script also needs Node.js, Docker and both Compose projects running. It uses [the Postman collection](postman/Task26.postman_collection.json) through Newman, checks the two databases and request logs, then briefly stops and restarts the Task 26 Account container for the outage scenario.

See [verification results](docs/task26/VERIFICATION.md) and [the code walkthrough](docs/task26/LEARNING_HANDOFF.md).
