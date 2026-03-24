# OmniTrust Windows Deployment Script
# Run with Administrator privileges

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "OmniTrust Windows Deployment Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$PROJECT_HOME = "d:\table\c4_preject"
$NGINX_HOME = "C:\nginx"

# Check Administrator privileges
$isAdmin = ([Security.Principal.WindowsPrincipal] [Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $isAdmin) {
    Write-Host "Please run this script with Administrator privileges!" -ForegroundColor Red
    exit 1
}

# Step 1: Check environment
Write-Host "`n[Step 1/5] Checking environment..." -ForegroundColor Yellow

# Check Java
try {
    $javaVersion = java -version 2>&1 | Select-String "version"
    Write-Host "Java: $javaVersion" -ForegroundColor Green
} catch {
    Write-Host "Java not found, please install JDK 17 first!" -ForegroundColor Red
    exit 1
}

# Check Maven
try {
    $mavenVersion = mvn -version 2>&1 | Select-String "Apache Maven"
    Write-Host "Maven: $mavenVersion" -ForegroundColor Green
} catch {
    Write-Host "Maven not found, please install Maven first!" -ForegroundColor Red
    exit 1
}

# Check Node.js
try {
    $nodeVersion = node -v
    Write-Host "Node.js: $nodeVersion" -ForegroundColor Green
} catch {
    Write-Host "Node.js not found, please install Node.js 18 first!" -ForegroundColor Red
    exit 1
}

# Step 2: Build backend
Write-Host "`n[Step 2/5] Building backend services..." -ForegroundColor Yellow
Set-Location $PROJECT_HOME
mvn clean install -DskipTests

if ($LASTEXITCODE -ne 0) {
    Write-Host "Backend build failed!" -ForegroundColor Red
    exit 1
}

Write-Host "Backend build completed" -ForegroundColor Green

# Step 3: Build frontend
Write-Host "`n[Step 3/5] Building frontend..." -ForegroundColor Yellow
Set-Location "$PROJECT_HOME\frontend"
npm install
npm run build

if ($LASTEXITCODE -ne 0) {
    Write-Host "Frontend build failed!" -ForegroundColor Red
    exit 1
}

Write-Host "Frontend build completed" -ForegroundColor Green

# Step 4: Deploy frontend to Nginx
Write-Host "`n[Step 4/5] Deploying frontend to Nginx..." -ForegroundColor Yellow

if (Test-Path "$NGINX_HOME\html") {
    Copy-Item -Recurse -Force "$PROJECT_HOME\frontend\dist\*" "$NGINX_HOME\html\"
    Write-Host "Frontend files deployed to Nginx" -ForegroundColor Green
} else {
    Write-Host "Nginx directory not found: $NGINX_HOME" -ForegroundColor Yellow
    Write-Host "Skipping Nginx deployment, please configure manually" -ForegroundColor Yellow
}

# Step 5: Start services
Write-Host "`n[Step 5/5] Starting services..." -ForegroundColor Yellow

# Start Nginx
if (Test-Path "$NGINX_HOME\nginx.exe") {
    Write-Host "Starting Nginx..." -ForegroundColor Green
    Start-Process "$NGINX_HOME\nginx.exe" -WorkingDirectory $NGINX_HOME -WindowStyle Hidden
}

# Start backend services
$services = @(
    @{Name="API Gateway"; Port=8080; Jar="api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar"},
    @{Name="Policy Manager"; Port=8081; Jar="policy-manager\target\policy-manager-1.0.0-SNAPSHOT.jar"},
    @{Name="Data Collector"; Port=8085; Jar="data-collector\target\data-collector-1.0.0-SNAPSHOT.jar"},
    @{Name="Blockchain Service"; Port=8082; Jar="blockchain-service\target\blockchain-service-1.0.0-SNAPSHOT.jar"},
    @{Name="Alert Service"; Port=8084; Jar="alert-service\target\alert-service-1.0.0-SNAPSHOT.jar"},
    @{Name="Attack Automation"; Port=8083; Jar="attack-automation\target\attack-automation-1.0.0-SNAPSHOT.jar"}
)

foreach ($service in $services) {
    $jarPath = "$PROJECT_HOME\$($service.Jar)"

    if (Test-Path $jarPath) {
        Write-Host "Starting $($service.Name) (Port: $($service.Port))..." -ForegroundColor Green
        Start-Process "java" -ArgumentList "-Xms512m -Xmx1g -XX:+UseG1GC -jar `"$jarPath`" --server.port=$($service.Port)" -WindowStyle Hidden
        Start-Sleep -Seconds 5
    } else {
        Write-Host "JAR file not found: $jarPath" -ForegroundColor Red
    }
}

# Complete
Write-Host "`n========================================" -ForegroundColor Green
Write-Host "Deployment completed!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host "`nAccess URL: http://localhost" -ForegroundColor Cyan
Write-Host "`nService ports:" -ForegroundColor Cyan
Write-Host "  Frontend: 80" -ForegroundColor White
Write-Host "  API Gateway: 8080" -ForegroundColor White
Write-Host "  Policy Manager: 8081" -ForegroundColor White
Write-Host "  Blockchain Service: 8082" -ForegroundColor White
Write-Host "  Attack Automation: 8083" -ForegroundColor White
Write-Host "  Alert Service: 8084" -ForegroundColor White
Write-Host "  Data Collector: 8085" -ForegroundColor White
Write-Host "`nTo stop services: Run stop-services.bat" -ForegroundColor Yellow
