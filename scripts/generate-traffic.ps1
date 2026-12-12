# Generates normal traffic and some errors so metrics and logs appear in Grafana.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\generate-traffic.ps1 [-BaseUrl http://localhost:8080] [-Rounds 30]
param(
    [string]$BaseUrl = "http://localhost:8080",
    [int]$Rounds = 30
)

function Send-Request([string]$Method, [string]$Path, $Body = $null) {
    $params = @{ Method = $Method; Uri = "$BaseUrl$Path"; ContentType = "application/json"; UseBasicParsing = $true }
    if ($Body) { $params.Body = ($Body | ConvertTo-Json) }
    try {
        $r = Invoke-WebRequest @params
        Write-Host "$Method $Path -> $($r.StatusCode)"
        return $r.Content
    } catch {
        $code = $_.Exception.Response.StatusCode.value__
        Write-Host "$Method $Path -> $code" -ForegroundColor Yellow
        return $null
    }
}

# Create one user that the tasks will belong to
$userJson = Send-Request POST "/users/add" @{ name = "Traffic User"; email = "traffic@example.com"; userType = "USER" }
$userId = ($userJson | ConvertFrom-Json).id

for ($i = 1; $i -le $Rounds; $i++) {
    # ---- normal requests ----
    $taskJson = Send-Request POST "/tasks/add" @{ userId = $userId; title = "Task $i"; description = "demo $i"; dueDate = "2026-12-31"; status = "PENDING" }
    $taskId = ($taskJson | ConvertFrom-Json).id
    Send-Request GET "/tasks/all" | Out-Null
    Send-Request GET "/tasks/$taskId" | Out-Null
    Send-Request GET "/tasks/searched?title=Task" | Out-Null
    Send-Request GET "/users/search?name=Traffic" | Out-Null

    # ---- a few errors every 3rd round ----
    if ($i % 3 -eq 0) {
        Send-Request GET "/tasks/999999" | Out-Null           # task not found -> 500 (ERROR log)
        Send-Request GET "/tasks/abc" | Out-Null              # invalid id      -> 400 (WARN log)
        Send-Request GET "/tasks/search" | Out-Null           # missing param   -> 400 (WARN log)
        Send-Request GET "/does-not-exist" | Out-Null         # unknown URL     -> 404 (WARN log)
    }
    Start-Sleep -Milliseconds 300
}
Write-Host "Done. Open Grafana at http://localhost:3000"
