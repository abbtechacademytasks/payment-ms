[CmdletBinding()]
param(
    [string]$AccountProject = (Join-Path $PSScriptRoot '../../account-ms'),
    [string]$AccountUrl = 'http://localhost:8081',
    [string]$PaymentUrl = 'http://localhost:8082'
)

$ErrorActionPreference = 'Stop'
$accountDirectory = (Resolve-Path -LiteralPath $AccountProject).Path
$paymentDirectory = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$collection = Join-Path $paymentDirectory 'postman/Task26.postman_collection.json'
$npx = if ($IsWindows -or $env:OS -eq 'Windows_NT') { 'npx.cmd' } else { 'npx' }

function Invoke-NewmanFolder([string]$Folder) {
    & $npx --yes --package newman@6.2.3 newman run $collection --folder $Folder `
        --env-var "accountUrl=$AccountUrl" --env-var "paymentUrl=$PaymentUrl" --color off
    if ($LASTEXITCODE -ne 0) { throw "Postman folder failed: $Folder" }
}

function Invoke-DatabaseQuery([string]$Directory, [string]$Service, [string]$Sql) {
    $rows = $Sql | docker compose --project-directory $Directory exec -T $Service sh -c `
        'psql -X -qAt -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
    if ($LASTEXITCODE -ne 0) { throw "Database query failed: $Service" }
    return $rows
}

foreach ($server in @($AccountUrl, $PaymentUrl)) {
    $swagger = Invoke-WebRequest -Uri "$server/swagger-ui/index.html" -UseBasicParsing
    if ($swagger.StatusCode -ne 200 -or $swagger.Content -notmatch 'Swagger UI') {
        throw "Swagger UI did not load at $server"
    }
}
'PASS: both Swagger UI pages load'

Invoke-NewmanFolder 'Live'

$accountSeed = Invoke-DatabaseQuery $accountDirectory 'account-db' @'
SELECT
    (SELECT count(*) FROM users) >= 5 AND
    (SELECT count(*) FROM accounts) >= 8 AND
    (SELECT count(*) FROM users WHERE role = 'ADMIN') >= 1 AND
    (SELECT count(*) FROM users
        WHERE email LIKE 'e2e-%@example.test' AND password ~ '^[$]2[aby][$]') > 0;
'@
if ($accountSeed -ne 't') { throw 'Demo counts or registration BCrypt check failed' }
'PASS: account fixtures are present and the registered password is stored as BCrypt'

$login = Invoke-RestMethod -Method POST -Uri "$AccountUrl/api/auth/login" -ContentType 'application/json' `
    -Body '{"email":"ana@example.test","password":"Task26Demo123!"}'
$payload = $login.accessToken.Split('.')[1].Replace('-', '+').Replace('_', '/')
$payload = $payload.PadRight([int]([math]::Ceiling($payload.Length / 4.0) * 4), '=')
$claims = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($payload)) | ConvertFrom-Json
if ($claims.sub -ne 'ana@example.test' -or $claims.userId -ne 2 -or $claims.role -ne 'USER' -or
    ($claims.exp - $claims.iat) -ne 3600 -or $claims.PSObject.Properties.Name -contains 'password') {
    throw 'JWT claim contract failed'
}
'PASS: JWT subject, userId, role and one-hour expiry are correct'

$paymentSeed = Invoke-DatabaseQuery $paymentDirectory 'payment-db' 'SELECT count(*) >= 20 FROM payments;'
if ($paymentSeed -ne 't') { throw 'Payment fixtures are missing' }

$requestId = Invoke-DatabaseQuery $paymentDirectory 'payment-db' @'
SELECT description FROM payments
WHERE description LIKE 'task26-%' AND status = 'COMPLETED' AND account_id = 1
  AND account_number = 'AZ0000000000000001' AND amount = 12.50
ORDER BY id DESC LIMIT 1;
'@
if ($requestId -notmatch '^task26-[0-9a-f-]{36}$') { throw 'Persisted payment did not reference account ID 1' }
"PASS: payment is present in paymentdb with account ID 1 and correct status"

$accountLogs = docker compose --project-directory $accountDirectory logs --no-color account-ms
if ($LASTEXITCODE -ne 0) { throw 'Could not read account logs' }
$paymentLogs = docker compose --project-directory $paymentDirectory logs --no-color payment-ms
if ($LASTEXITCODE -ne 0) { throw 'Could not read payment logs' }
if (-not ($accountLogs | Select-String -SimpleMatch $requestId -Quiet) -or
    -not ($paymentLogs | Select-String -SimpleMatch $requestId -Quiet)) {
    throw 'X-Request-Id was not found in both service logs'
}
"PASS: same request ID in both service logs ($requestId)"

try {
    docker compose --project-directory $accountDirectory stop account-ms
    if ($LASTEXITCODE -ne 0) { throw 'Could not stop the Task 26 account container' }
    Invoke-NewmanFolder 'Account outage'
} finally {
    docker compose --project-directory $accountDirectory start account-ms
    if ($LASTEXITCODE -ne 0) { throw 'Could not restart the Task 26 account container' }
}
$ready = $false
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    try {
        $ready = (Invoke-WebRequest -Uri "$AccountUrl/v3/api-docs" -UseBasicParsing -TimeoutSec 2).StatusCode -eq 200
    } catch {
        # A restarted Spring Boot instance needs time before its HTTP port answers.
    }
    if ($ready) { break }
    Start-Sleep -Seconds 1
}
if (-not $ready) { throw 'Account service did not become ready after the outage scenario' }
'PASS: account-ms recovered after the outage check'
