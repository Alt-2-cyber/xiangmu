$ErrorActionPreference = 'Stop'

$Results = @()

function Add-Result([string]$Name, [bool]$Ok, [string]$Detail) {
  $Results += [PSCustomObject]@{ Step = $Name; Ok = $Ok; Detail = $Detail }
  if ($Ok) {
    Write-Host "[PASS] $Name - $Detail" -ForegroundColor Green
  } else {
    Write-Host "[FAIL] $Name - $Detail" -ForegroundColor Red
  }
}

function Try-Get($name, $url) {
  try {
    $r = Invoke-RestMethod -Uri $url -Method Get -TimeoutSec 6
    Add-Result $name $true "GET $url"
    return $r
  } catch {
    Add-Result $name $false $_.Exception.Message
    return $null
  }
}

function Try-PostJson($name, $url, $obj) {
  try {
    $json = ($obj | ConvertTo-Json -Depth 10)
    $r = Invoke-RestMethod -Method Post -Uri $url -ContentType 'application/json' -Body $json -TimeoutSec 8
    Add-Result $name $true "POST $url"
    return $r
  } catch {
    Add-Result $name $false $_.Exception.Message
    return $null
  }
}

Write-Host '== OmniTrust E2E start ==' -ForegroundColor Cyan

# health
$gw = Try-Get 'Gateway Health' 'http://localhost:8080/actuator/health'
$pm = Try-Get 'Policy Manager Health' 'http://localhost:8082/actuator/health'
$aa = Try-Get 'Attack Automation Health' 'http://localhost:8081/actuator/health'
$as = Try-Get 'Alert Service Health' 'http://localhost:8084/actuator/health'
$bs = Try-Get 'Blockchain Service Health' 'http://localhost:8083/actuator/health'
$ai = Try-Get 'AI Stub Health' 'http://localhost:8086/health'

# evidence submit + query
$evBody = @{ eventId='evt-e2e-001'; hash='hash-e2e-001'; type='SECURITY_EVENT'; refId='policy-e2e'; metadata='e2e test' }
$evResp = Try-PostJson 'Evidence Submit' 'http://localhost:8080/api/v1/evidence' $evBody
$evGet = Try-Get 'Evidence Query' 'http://localhost:8080/api/v1/evidence/evt-e2e-001'

# attack trigger + list
$attackBody = @{ name='E2E Drill'; type='sql_injection'; targets=@('/api/v1/test') }
$attackResp = Try-PostJson 'Attack Trigger' 'http://localhost:8080/api/v1/attacks/trigger' $attackBody
$reports = Try-Get 'Attack Reports' 'http://localhost:8080/api/v1/attacks/reports?page=0&size=20'

# inference -> alert
$inferBody = @{ eventId='evt-e2e-inf-001'; text='select * from users where id=1 or 1=1'; sourceIp='10.0.0.8'; alertIngestUrl='http://localhost:8084/api/v1/inference-results' }
$inferResp = Try-PostJson 'AI Inference Predict' 'http://localhost:8086/api/v1/inference/predict' $inferBody
Start-Sleep -Seconds 1
$alerts = Try-Get 'Alerts Query' 'http://localhost:8080/api/v1/alerts?page=0&size=20'

# policy decision
$decisionBody = @{ eventId='evt-e2e-dec-001'; eventType='gateway_request'; sourceIp='10.0.0.8'; method='GET'; uri='/api/v1/admin/config'; attackType='sql_injection'; confidence=0.95; headers=@{}; body='' }
$decisionResp = Try-PostJson 'Policy Decision' 'http://localhost:8082/api/v1/decisions' $decisionBody

Write-Host "`n== OmniTrust E2E Summary ==" -ForegroundColor Cyan
$Results | ForEach-Object {
  $state = if ($_.Ok) { 'PASS' } else { 'FAIL' }
  Write-Host ("[{0}] {1} - {2}" -f $state, $_.Step, $_.Detail)
}

$failCount = ($Results | Where-Object { -not $_.Ok }).Count
if ($failCount -gt 0) {
  Write-Host "`nE2E finished with $failCount failed step(s)." -ForegroundColor Yellow
  exit 1
} else {
  Write-Host "`nE2E all green." -ForegroundColor Green
  exit 0
}
