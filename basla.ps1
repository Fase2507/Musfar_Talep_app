$ErrorActionPreference = 'Stop'
$kokDizin = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "Musfar Talep Sistemi başlatılıyor..." -ForegroundColor Cyan

function Test-DockerEngine {
    & docker info --format '{{.ServerVersion}}' *> $null
    return $LASTEXITCODE -eq 0
}

function Start-DockerDesktop {
    $adaylar = @()
    if ($env:ProgramFiles) {
        $adaylar += "$env:ProgramFiles\Docker\Docker\Docker Desktop.exe"
    }
    if (${env:ProgramFiles(x86)}) {
        $adaylar += "${env:ProgramFiles(x86)}\Docker\Docker\Docker Desktop.exe"
    }
    if ($env:LOCALAPPDATA) {
        $adaylar += "$env:LOCALAPPDATA\Docker\Docker Desktop.exe"
    }
    foreach ($aday in $adaylar) {
        if (Test-Path -LiteralPath $aday) {
            Start-Process -FilePath $aday
            return $true
        }
    }
    return $false
}

function Test-ViteDinliyor {
    $baglanti = Get-NetTCPConnection -LocalPort 5173 -State Listen -ErrorAction SilentlyContinue
    return [bool]$baglanti
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Write-Host "Docker bulunamadı. Docker Desktop'ı kurup bu betiği yeniden çalıştırın." -ForegroundColor Red
    exit 1
}

if (-not (Test-DockerEngine)) {
    Write-Host "Docker engine kapalı, Docker Desktop başlatılıyor..." -ForegroundColor Yellow
    if (-not (Start-DockerDesktop)) {
        Write-Host "Docker Desktop bulunamadı. Elle başlatıp bu betiği yeniden çalıştırın." -ForegroundColor Red
        exit 1
    }
    $baslangic = Get-Date
    $hazir = $false
    while (((Get-Date) - $baslangic).TotalSeconds -lt 90) {
        Start-Sleep -Seconds 3
        if (Test-DockerEngine) {
            $hazir = $true
            break
        }
    }
    if (-not $hazir) {
        Write-Host "Docker engine 90 saniye içinde hazır olmadı. Docker Desktop'ı açıp yeniden deneyin." -ForegroundColor Red
        exit 1
    }
}

Write-Host "Docker engine hazır." -ForegroundColor Green
Write-Host "Konteynerler başlatılıyor (mysql, backend, frontend)..." -ForegroundColor Yellow

Push-Location $kokDizin
try {
    & docker compose up -d --wait --wait-timeout 180
    if ($LASTEXITCODE -ne 0) {
        Write-Host "Konteynerler başlatılamadı. Ayrıntı için 'docker compose logs' çalıştırın." -ForegroundColor Red
        exit 1
    }
}
finally {
    Pop-Location
}

Write-Host "Konteynerler ayakta." -ForegroundColor Green

if (Test-ViteDinliyor) {
    Write-Host "Vite 5173 portunda zaten çalışıyor." -ForegroundColor Green
}
else {
    Write-Host "Vite 5173 portunda başlatılıyor..." -ForegroundColor Yellow
    Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/c', 'npm --prefix frontend run dev >> frontend\vite.log 2>&1' `
        -WorkingDirectory $kokDizin `
        -WindowStyle Hidden

    $viteBaslangic = Get-Date
    $viteHazir = $false
    while (((Get-Date) - $viteBaslangic).TotalSeconds -lt 60) {
        Start-Sleep -Seconds 1
        if (Test-ViteDinliyor) {
            $viteHazir = $true
            break
        }
    }
    if ($viteHazir) {
        Write-Host "Vite 5173 portunda hazır." -ForegroundColor Green
    }
    else {
        Write-Host "Vite 5173 portunda başlamadı. Elle 'npm --prefix frontend run dev' çalıştırın." -ForegroundColor Red
    }
}

Write-Host ""
Write-Host "Erişim adresleri:" -ForegroundColor Cyan
Write-Host "  Vite (geliştirme) : http://localhost:5173"
Write-Host "  Konteyner arayüzü : http://localhost:3000"
Write-Host "  Backend API       : http://localhost:8081/api"
Write-Host ""
Write-Host "Demo giriş: elif@musfar.local / 1234"
