# Build SPA into Spring Boot JAR and republish via Cloudflare quick tunnel.
$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$Deploy = Join-Path $Root '.deploy'
$Bin = Join-Path $Deploy 'bin'
$Cloudflared = Join-Path $Bin 'cloudflared.exe'
$Port = 8181
$UrlFile = Join-Path $Deploy 'PUBLIC_URL.txt'

New-Item -ItemType Directory -Force -Path $Deploy, $Bin | Out-Null

if (-not $env:NSMS_JWT_SECRET -or $env:NSMS_JWT_SECRET.Length -lt 32) {
  throw 'Set $env:NSMS_JWT_SECRET (32+ random characters) before publishing'
}

Write-Host '==> Building frontend'
Set-Location (Join-Path $Root 'frontend')
npm run build
$static = Join-Path $Root 'backend\src\main\resources\static'
if (Test-Path $static) { Remove-Item -Recurse -Force $static }
New-Item -ItemType Directory -Force -Path $static | Out-Null
Copy-Item -Recurse -Force (Join-Path $Root 'frontend\dist\*') $static

Write-Host '==> Stopping API on port' $Port '(releases JAR lock)'
Get-NetTCPConnection -LocalPort $Port -ErrorAction SilentlyContinue |
  ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }
Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" |
  Where-Object { $_.CommandLine -match 'backend-0.0.1-SNAPSHOT|NsmsApplication' } |
  ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
Start-Sleep -Seconds 2

Write-Host '==> Packaging backend'
Set-Location (Join-Path $Root 'backend')
.\mvnw.cmd -q -DskipTests package
if ($LASTEXITCODE -ne 0) { throw "Maven package failed with exit $LASTEXITCODE" }
$jar = Get-ChildItem (Join-Path $Root 'backend\target\*.jar') |
  Where-Object { $_.Name -notmatch 'original' } |
  Select-Object -First 1
if (-not $jar) { throw 'JAR not found' }

Write-Host '==> Starting API on port' $Port

$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/nsms?allowPublicKeyRetrieval=true&serverTimezone=UTC'
$env:SPRING_DATASOURCE_USERNAME = 'root'
$env:SPRING_DATASOURCE_PASSWORD = ''
$env:NSMS_CORS_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173,https://*.trycloudflare.com,https://*.onrender.com,https://*.up.railway.app'

$java = Start-Process -FilePath 'java' -ArgumentList '-jar', $jar.FullName, "--server.port=$Port" `
  -WorkingDirectory (Join-Path $Root 'backend') -WindowStyle Hidden -PassThru
Write-Host "Java PID $($java.Id)"

$ready = $false
for ($i = 0; $i -lt 45; $i++) {
  try {
    $health = curl.exe -s "http://127.0.0.1:$Port/actuator/health"
    if ($health -match '"status"\s*:\s*"UP"') { $ready = $true; break }
  } catch {}
  Start-Sleep -Seconds 2
}
if (-not $ready) { throw 'Backend failed to become healthy' }

if (-not (Test-Path $Cloudflared)) {
  Write-Host '==> Downloading cloudflared'
  curl.exe -L --retry 3 -o $Cloudflared `
    'https://github.com/cloudflare/cloudflared/releases/download/2026.10.7/cloudflared-windows-amd64.exe'
}

Write-Host '==> Restarting Cloudflare tunnel'
Get-Process -Name cloudflared -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
$outLog = Join-Path $Deploy 'cloudflared.out.log'
$errLog = Join-Path $Deploy 'cloudflared.err.log'
Remove-Item $outLog, $errLog -ErrorAction SilentlyContinue
Start-Process -FilePath $Cloudflared `
  -ArgumentList 'tunnel', '--url', "http://127.0.0.1:$Port", '--no-autoupdate' `
  -RedirectStandardOutput $outLog -RedirectStandardError $errLog -WindowStyle Hidden | Out-Null

$publicUrl = $null
for ($i = 0; $i -lt 30; $i++) {
  Start-Sleep -Seconds 1
  $text = ''
  if (Test-Path $errLog) { $text += Get-Content $errLog -Raw -ErrorAction SilentlyContinue }
  if (Test-Path $outLog) { $text += Get-Content $outLog -Raw -ErrorAction SilentlyContinue }
  if ($text -match 'https://[a-z0-9-]+\.trycloudflare\.com') {
    $publicUrl = $Matches[0]
    break
  }
}
if (-not $publicUrl) { throw 'Tunnel URL not found in cloudflared logs' }

Set-Content -Path $UrlFile -Value $publicUrl
Write-Host ''
Write-Host "Online URL: $publicUrl"
Write-Host "Saved to $UrlFile"
