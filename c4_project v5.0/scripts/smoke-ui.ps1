$ErrorActionPreference = 'Continue'

$routes = @(
  'http://localhost:3000/dashboard',
  'http://localhost:3000/alerts',
  'http://localhost:3000/policies',
  'http://localhost:3000/evidences',
  'http://localhost:3000/attacks',
  'http://localhost:3000/threat-intel',
  'http://localhost:3000/siem',
  'http://localhost:3000/forensics',
  'http://localhost:3000/playbooks',
  'http://localhost:3000/risk-center',
  'http://localhost:3000/asset-inventory',
  'http://localhost:3000/compliance',
  'http://localhost:3000/audit-center',
  'http://localhost:3000/reports',
  'http://localhost:3000/system-settings',
  'http://localhost:3000/users',
  'http://localhost:3000/api-keys',
  'http://localhost:3000/integrations',
  'http://localhost:3000/health-checks'
)

Write-Host "== OmniTrust UI smoke check ==" -ForegroundColor Cyan
$failed = 0

foreach ($url in $routes) {
  try {
    $resp = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 6
    if ($resp.StatusCode -ge 200 -and $resp.StatusCode -lt 400) {
      Write-Host "[PASS] $url" -ForegroundColor Green
    } else {
      Write-Host "[FAIL] $url -> $($resp.StatusCode)" -ForegroundColor Red
      $failed++
    }
  } catch {
    Write-Host "[FAIL] $url -> $($_.Exception.Message)" -ForegroundColor Red
    $failed++
  }
}

if ($failed -gt 0) {
  Write-Host "`nUI smoke finished with $failed failed route(s)." -ForegroundColor Yellow
  exit 1
}

Write-Host "`nUI smoke all passed." -ForegroundColor Green
exit 0
