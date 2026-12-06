# Task 26 verification

Verified on 7 December 2026 with Java 21, Docker Desktop, PostgreSQL 17 and Newman 6.2.3. Both Compose projects were started on separate networks. Account used local host port 15432 for PostgreSQL because another project occupied 5432. The repository default remains 5432. Payment database used 5433. Payment reached Account at `host.docker.internal:8081`.

| Check | Result |
|---|---|
| Gradle `check bootJar` | 3 Account tests and 24 Payment tests passed |
| Both Swagger UIs and OpenAPI documents | Loaded, with Bearer authorization available |
| Register and log in | 201 and 200, BCrypt hash in PostgreSQL, signed one-hour JWT claims validated |
| Missing JWT and roles | Account returned 401 without a token, USER received 403, ADMIN received 200 |
| Valid payment | 201 COMPLETED, stored in `paymentdb` with `account_id=1` |
| Authorization relay | Payment returned the upstream 401 for a missing token |
| Missing account | 404 with `Hesab tapılmadı: AZ9999999999999999` |
| BLOCKED account and currency mismatch | Both returned 400 |
| Account ownership | Another user's account returned 403, ADMIN could create the payment |
| Account service stopped | Payment returned 503 with the shared JSON error format |
| Request ID | Both service logs contained `task26-a69052f9-d48a-43f7-8331-f52be56ddc98` |

Newman executed 23 requests and 47 assertions with zero failures. The [verification script](../../scripts/verify-task26.ps1) runs the collection and checks both PostgreSQL databases and logs. It starts Account again after the outage check. The data in this run was synthetic.

## Swagger screenshots

![Account Swagger with auth and account endpoints](account-swagger.jpg)

![Payment Swagger with payment endpoints](payment-swagger.jpg)
