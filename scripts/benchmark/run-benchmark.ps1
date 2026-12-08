param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$EmployeeEmail = "employee@cityfix.local",
    [string]$EmployeePassword = $env:DEMO_EMPLOYEE_PASSWORD,
    [string]$DbContainer = "cityfix-postgres",
    [string]$DbUser = "cityfix",
    [string]$DbName = "cityfix",
    [int]$WarmupRequests = 20,
    [int]$MeasuredRequests = 100,
    [int]$PageSize = 20,
    [switch]$CleanupAfter
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($EmployeePassword)) {
    throw "Set -EmployeePassword or DEMO_EMPLOYEE_PASSWORD environment variable before running the benchmark."
}

function Invoke-Sql([string]$Sql) {
    $Sql | docker exec -i $DbContainer psql -U $DbUser -d $DbName
}

function Measure-Endpoint([string]$Token, [string]$Label) {
    $uri = "$BaseUrl/api/requests?status=NEW&districtId=1&page=0&size=$PageSize&sort=createdAt,desc"
    $headers = @{ Authorization = "Bearer $Token" }

    for ($i = 0; $i -lt $WarmupRequests; $i++) {
        Invoke-WebRequest -Uri $uri -Headers $headers -UseBasicParsing | Out-Null
    }

    $timings = New-Object System.Collections.Generic.List[double]
    $payloadBytes = 0
    for ($i = 0; $i -lt $MeasuredRequests; $i++) {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $resp = Invoke-WebRequest -Uri $uri -Headers $headers -UseBasicParsing
        $sw.Stop()
        $timings.Add($sw.Elapsed.TotalMilliseconds)
        $payloadBytes = [System.Text.Encoding]::UTF8.GetByteCount($resp.Content)
    }

    $sorted = $timings | Sort-Object
    $p50Index = [math]::Floor(0.50 * ($sorted.Count - 1))
    $p95Index = [math]::Ceiling(0.95 * $sorted.Count) - 1
    $avg = ($sorted | Measure-Object -Average).Average

    Write-Output "=== $Label ==="
    Write-Output ("Requests: {0} warmup + {1} measured | pageSize={2} | payloadBytes={3}" -f $WarmupRequests, $MeasuredRequests, $PageSize, $payloadBytes)
    Write-Output ("avg={0:N2} ms | p50={1:N2} ms | p95={2:N2} ms | min={3:N2} ms | max={4:N2} ms" -f $avg, $sorted[$p50Index], $sorted[$p95Index], $sorted[0], $sorted[$sorted.Count - 1])
}

Write-Output "1. Seeding 10,000 synthetic service_requests into $DbContainer..."
Get-Content -Raw "scripts/benchmark/seed_10k_requests.sql" | docker exec -i $DbContainer psql -U $DbUser -d $DbName

Write-Output "2. Authenticating as employee ($EmployeeEmail)..."
$loginBody = @{ email = $EmployeeEmail; password = $EmployeePassword } | ConvertTo-Json
$loginResp = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -ContentType "application/json" -Body $loginBody
$token = $loginResp.accessToken

$explainQuery = "EXPLAIN (ANALYZE, BUFFERS) SELECT id, title, status, district_id, created_at FROM service_requests WHERE status = 'NEW' AND district_id = 1 ORDER BY created_at DESC LIMIT $PageSize OFFSET 0;"

Write-Output "3. Baseline measurement (WITHOUT compound index)..."
Invoke-Sql "DROP INDEX IF EXISTS idx_service_requests_status_district_created_at; ANALYZE service_requests;"
Invoke-Sql $explainQuery
Measure-Endpoint -Token $token -Label "BEFORE compound index (status, district_id, created_at DESC)"

Write-Output "4. Creating compound index and repeating identical measurement..."
Invoke-Sql "CREATE INDEX idx_service_requests_status_district_created_at ON service_requests (status, district_id, created_at DESC); ANALYZE service_requests;"
Invoke-Sql $explainQuery
Measure-Endpoint -Token $token -Label "AFTER compound index (status, district_id, created_at DESC)"

if ($CleanupAfter) {
    Write-Output "5. Cleaning up synthetic benchmark rows..."
    Invoke-Sql "DELETE FROM service_requests WHERE citizen_id IN (SELECT id FROM users WHERE email = 'bench-citizen@cityfix.local'); DELETE FROM users WHERE email = 'bench-citizen@cityfix.local'; ANALYZE service_requests;"
}
