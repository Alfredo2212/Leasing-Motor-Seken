#Requires -Version 5.1
$ErrorActionPreference = "Continue"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$Root = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path (Join-Path $Root "docker-compose.yml"))) {
  $Root = $PSScriptRoot
}
Set-Location $Root
$InstallerDir = Join-Path $Root "installers"
$WslMsiName = "wsl.3.0.3.0.x64.msi"
$DockerExeName = "Docker Desktop Installer.exe"
$WslUrl = "https://github.com/microsoft/WSL/releases/download/3.0.3/wsl.3.0.3.0.x64.msi"
$DockerUrl = "https://desktop.docker.com/win/main/amd64/Docker%20Desktop%20Installer.exe"

function Write-Step($text) {
  Write-Host ""
  Write-Host "=== $text ===" -ForegroundColor Cyan
}

function Write-Info($text) { Write-Host $text }
function Write-Warn($text) { Write-Host $text -ForegroundColor Yellow }
function Write-Err($text) { Write-Host $text -ForegroundColor Red }

function Test-Admin {
  $id = [Security.Principal.WindowsIdentity]::GetCurrent()
  $p = New-Object Security.Principal.WindowsPrincipal($id)
  return $p.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
}

function Request-Admin {
  if (Test-Admin) { return }
  Write-Info "Meminta izin Administrator..."
  $bat = Join-Path $Root "Xentrix.bat"
  Start-Process -FilePath $bat -Verb RunAs
  exit 0
}

function Test-RebootPending {
  $p = "HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\WindowsUpdate\Auto Update\RebootRequired"
  if (Test-Path $p) { return $true }
  $cbs = "HKLM:\SOFTWARE\Microsoft\Windows\CurrentVersion\Component Based Servicing\RebootPending"
  if (Test-Path $cbs) { return $true }
  return $false
}

function Request-Reboot($alasan) {
  $bat = Join-Path $Root "Xentrix.bat"
  New-Item -Path "HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce" -Force | Out-Null
  Set-ItemProperty -Path "HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce" -Name "XentrixStartServer" -Value "`"$bat`""
  Write-Warn $alasan
  Write-Warn "Windows akan restart dalam 20 detik. Setelah login, klik Xentrix.bat lagi jika tidak terbuka sendiri."
  shutdown.exe /r /t 20 /c "Xentrix: restart agar WSL dan Docker siap."
  Read-Host "Tekan Enter untuk menutup jendela ini"
  exit 0
}

function Find-File($directory, $patterns) {
  if (-not (Test-Path $directory)) { return $null }
  foreach ($pattern in $patterns) {
    $hit = Get-ChildItem -Path $directory -Filter $pattern -File -ErrorAction SilentlyContinue |
      Sort-Object LastWriteTime -Descending |
      Select-Object -First 1
    if ($hit) { return $hit.FullName }
  }
  return $null
}

function Get-RemoteFile($uri, $outFile) {
  New-Item -ItemType Directory -Force -Path (Split-Path $outFile) | Out-Null
  Write-Info "Mengunduh $(Split-Path $outFile -Leaf) ..."
  try {
    Start-BitsTransfer -Source $uri -Destination $outFile -DisplayName "Xentrix" -ErrorAction Stop
    return $true
  } catch {
    try {
      Invoke-WebRequest -Uri $uri -OutFile $outFile -UseBasicParsing
      return $true
    } catch {
      Write-Warn "Gagal mengunduh: $($_.Exception.Message)"
      return $false
    }
  }
}

function Get-FeatureState($name) {
  try {
    $f = Get-WindowsOptionalFeature -Online -FeatureName $name -ErrorAction Stop
    return $f.State.ToString()
  } catch {
    return "Unknown"
  }
}

function Enable-WslWindowsFeatures {
  Write-Step "Menyalakan komponen WSL Windows"
  $needReboot = $false
  foreach ($name in @("Microsoft-Windows-Subsystem-Linux", "VirtualMachinePlatform")) {
    $state = Get-FeatureState $name
    if ($state -eq "Enabled") {
      Write-Info "$name sudah nyala."
      continue
    }
    Write-Info "Menyalakan $name ..."
    try {
      $r = Enable-WindowsOptionalFeature -Online -FeatureName $name -All -NoRestart -ErrorAction Stop
      if ($r.RestartNeeded) { $needReboot = $true }
    } catch {
      Write-Info "Mencoba DISM untuk $name ..."
      & dism.exe /online /enable-feature /featurename:$name /all /norestart | Out-Host
      if ($LASTEXITCODE -eq 3010) { $needReboot = $true }
      elseif ($LASTEXITCODE -ne 0 -and $LASTEXITCODE -ne $null) {
        Write-Warn "DISM $name kode $LASTEXITCODE"
        if ($LASTEXITCODE -eq 3010) { $needReboot = $true }
      }
    }
  }
  if ($needReboot -or (Test-RebootPending)) {
    Request-Reboot "Komponen Windows sudah diubah. Restart diperlukan sebelum WSL bisa dipakai."
  }
}

function Test-ModernWsl {
  $wsl = Get-Command wsl.exe -ErrorAction SilentlyContinue
  if (-not $wsl) { return $false }
  try {
    $out = & wsl.exe --version 2>&1 | Out-String
    return ($out -match "WSL version:")
  } catch {
    return $false
  }
}

function Invoke-WslSafe {
  param([string[]]$WslArgs)
  $wsl = Get-Command wsl.exe -ErrorAction SilentlyContinue
  if (-not $wsl) { return }
  try {
    & wsl.exe @WslArgs 2>&1 | Out-Host
  } catch {
    Write-Warn "Perintah wsl gagal. Lanjut langkah lain."
  }
}

function Install-WslEngine {
  Write-Step "Memasang WSL"
  if (Test-ModernWsl) {
    Write-Info "WSL sudah terpasang."
    Invoke-WslSafe @("--set-default-version", "2")
    return
  }

  Write-Info "Mencoba wsl --install (tanpa Ubuntu)..."
  Invoke-WslSafe @("--install", "--no-distribution", "--web-download")
  if (-not (Test-ModernWsl)) {
    Invoke-WslSafe @("--install", "--no-distribution")
  }
  if (-not (Test-ModernWsl)) {
    Invoke-WslSafe @("--update", "--web-download")
  }

  if (-not (Test-ModernWsl)) {
    $msi = Find-File $InstallerDir @($WslMsiName, "wsl*.x64.msi", "wsl*.msi")
    if (-not $msi) {
      $msi = Join-Path $InstallerDir $WslMsiName
      if (-not (Get-RemoteFile $WslUrl $msi)) {
        throw "WSL belum terpasang. Taruh $WslMsiName di folder installers, lalu klik Xentrix.bat lagi."
      }
    }
    Write-Info "Memasang $msi ..."
    $p = Start-Process -FilePath "msiexec.exe" -Wait -PassThru -ArgumentList @("/i", "`"$msi`"", "/qn", "/norestart")
    if ($p.ExitCode -notin 0, 1641, 3010) {
      throw "Pemasang WSL gagal (kode $($p.ExitCode))."
    }
    if ($p.ExitCode -in 1641, 3010 -or (Test-RebootPending)) {
      Request-Reboot "WSL sudah dipasang. Restart diperlukan sekali lagi."
    }
  }

  Invoke-WslSafe @("--set-default-version", "2")
  if (-not (Test-ModernWsl)) {
    if (Test-RebootPending) {
      Request-Reboot "WSL terpasang tapi belum aktif. Restart diperlukan."
    }
    Write-Warn "WSL belum menjawab --version. Lanjut memasang Docker. Kalau Docker gagal, restart PC lalu klik Xentrix.bat lagi."
  }
}

function Get-DockerDesktopExe {
  @(
    "$env:ProgramFiles\Docker\Docker\Docker Desktop.exe",
    "$env:LOCALAPPDATA\Programs\DockerDesktop\Docker Desktop.exe",
    "$env:LOCALAPPDATA\Programs\Docker\Docker\Docker Desktop.exe"
  ) | Where-Object { Test-Path $_ } | Select-Object -First 1
}

function Get-DockerCli {
  $fromPath = Get-Command docker.exe -ErrorAction SilentlyContinue
  if ($fromPath) { return $fromPath.Source }
  @(
    "$env:ProgramFiles\Docker\Docker\resources\bin\docker.exe",
    "$env:LOCALAPPDATA\Programs\DockerDesktop\resources\bin\docker.exe"
  ) | Where-Object { Test-Path $_ } | Select-Object -First 1
}

function Refresh-Path {
  $env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")
}

function Install-DockerEngine {
  Write-Step "Memasang Docker Desktop"
  if (Get-DockerDesktopExe) {
    Write-Info "Docker Desktop sudah terpasang."
    return
  }

  $setup = Find-File $InstallerDir @($DockerExeName, "Docker*Installer*.exe", "DockerDesktopInstaller.exe")
  if (-not $setup) {
    $setup = Join-Path $InstallerDir $DockerExeName
    if (-not (Get-RemoteFile $DockerUrl $setup)) {
      throw "Docker Desktop belum terpasang. Taruh '$DockerExeName' di folder installers, lalu klik Xentrix.bat lagi."
    }
  }

  Write-Info "Memasang Docker Desktop. Ini bisa beberapa menit..."
  $p = Start-Process -FilePath $setup -Wait -PassThru -ArgumentList @("install", "--quiet", "--accept-license", "--backend=wsl-2", "--always-run-service")
  if ($p.ExitCode -notin 0, 3010) {
    Write-Warn "Pemasangan all-users kode $($p.ExitCode). Mencoba pemasangan per-pengguna..."
    $p = Start-Process -FilePath $setup -Wait -PassThru -ArgumentList @("install", "--user", "--quiet", "--accept-license", "--backend=wsl-2")
  }
  if ($p.ExitCode -notin 0, 3010) {
    throw "Pemasang Docker Desktop gagal (kode $($p.ExitCode))."
  }

  try { net localgroup docker-users $env:USERNAME /add | Out-Null } catch {}
  Refresh-Path

  if (-not (Get-DockerDesktopExe)) {
    if (Test-RebootPending -or $p.ExitCode -eq 3010) {
      Request-Reboot "Docker Desktop sudah dipasang. Restart diperlukan."
    }
    throw "Docker Desktop terpasang tapi aplikasinya belum ketemu. Restart PC, lalu klik Xentrix.bat lagi."
  }
}

function Set-DockerAutoStart($exe) {
  try {
    Set-ItemProperty -Path "HKCU:\Software\Microsoft\Windows\CurrentVersion\Run" -Name "Docker Desktop" -Value "`"$exe`""
  } catch {}
}

function Wait-DockerReady {
  Write-Step "Menyalakan Docker Desktop"
  Refresh-Path
  $exe = Get-DockerDesktopExe
  if (-not $exe) { throw "Docker Desktop.exe tidak ditemukan." }
  Set-DockerAutoStart $exe
  $running = Get-Process -Name "Docker Desktop" -ErrorAction SilentlyContinue
  if (-not $running) {
    Start-Process -FilePath $exe
  }

  $cli = $null
  for ($i = 1; $i -le 60; $i++) {
    Refresh-Path
    $cli = Get-DockerCli
    if ($cli) {
      & $cli info 2>$null | Out-Null
      if ($LASTEXITCODE -eq 0) {
        Write-Info "Docker sudah Running."
        return $cli
      }
    }
    Write-Info "Menunggu Docker Running ($i/60)..."
    Start-Sleep -Seconds 5
  }
  throw "Docker Desktop belum Running setelah 5 menit. Buka Docker Desktop sampai status Running, lalu klik Xentrix.bat lagi."
}

function Get-WindowsMachineGuid {
  # Rahasia mesin untuk lisensi. Jangan tulis nilainya ke log.
  $regPath = "HKLM:\SOFTWARE\Microsoft\Cryptography"
  $machineGuid = ""
  try {
    $property = Get-ItemProperty -Path $regPath -Name "MachineGuid" -ErrorAction Stop
    if ($null -ne $property.MachineGuid) {
      $machineGuid = ([string]$property.MachineGuid).Trim()
    }
  } catch {
    throw "MachineGuid Windows tidak ditemukan. Server tidak dinyalakan."
  }
  if ([string]::IsNullOrWhiteSpace($machineGuid)) {
    throw "MachineGuid Windows tidak ditemukan. Server tidak dinyalakan."
  }
  return $machineGuid
}

function Set-DotEnvValue($file, $key, $value) {
  $lines = @()
  if (Test-Path $file) { $lines = Get-Content -Path $file -ErrorAction SilentlyContinue }
  $found = $false
  $out = foreach ($line in $lines) {
    if ($line -match ("^" + [regex]::Escape($key) + "=")) {
      $found = $true
      "$key=$value"
    } else {
      $line
    }
  }
  if (-not $found) { $out += "$key=$value" }
  $out | Set-Content -Path $file -Encoding ASCII
}

function New-DbPassword {
  $chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
  $rnd = New-Object System.Random
  return -join (1..24 | ForEach-Object { $chars[$rnd.Next(0, $chars.Length)] })
}

function Initialize-EnvFile {
  $envFile = Join-Path $Root ".env"
  $example = Join-Path $Root ".env.example"
  if (-not (Test-Path $envFile)) {
    Copy-Item $example $envFile
  }
  $raw = Get-Content $envFile -Raw
  if ($raw -match "ganti-dengan-password-panjang") {
    $pw = New-DbPassword
    Set-DotEnvValue $envFile "POSTGRES_PASSWORD" $pw
    Write-Info "Password database dibuat otomatis dan disimpan di .env"
  }
}

function Get-HttpPort {
  $busy = $false
  try {
    $busy = [bool](Get-NetTCPConnection -LocalPort 80 -State Listen -ErrorAction SilentlyContinue)
  } catch {
    $n = & netstat.exe -ano
    $busy = [bool]($n | Select-String -Pattern ":80\s+.*LISTENING")
  }
  if (-not $busy) { return 80 }

  Write-Warn "Port 80 sedang dipakai. Mencoba mematikan IIS..."
  Stop-Service W3SVC -Force -ErrorAction SilentlyContinue
  Start-Sleep -Seconds 2
  try {
    $busy = [bool](Get-NetTCPConnection -LocalPort 80 -State Listen -ErrorAction SilentlyContinue)
  } catch {
    $n = & netstat.exe -ano
    $busy = [bool]($n | Select-String -Pattern ":80\s+.*LISTENING")
  }
  if (-not $busy) { return 80 }
  Write-Warn "Port 80 tetap terpakai. Aplikasi akan memakai port 8080."
  return 8080
}

function Open-Firewall($port) {
  $name = "Xentrix HTTP"
  $existing = Get-NetFirewallRule -DisplayName $name -ErrorAction SilentlyContinue
  if (-not $existing) {
    New-NetFirewallRule -DisplayName $name -Direction Inbound -Protocol TCP -LocalPort 80,8080 -Action Allow | Out-Null
  }
}

function Start-App($dockerCli, $port) {
  Write-Step "Menyalakan Xentrix"
  Write-Info "Build pertama bisa lama: unduh image, kompilasi Java, bangun tampilan, isi data wilayah."
  Set-Location $Root
  & $dockerCli compose up -d --build --wait --wait-timeout 1200
  if ($LASTEXITCODE -ne 0) {
    Write-Err "Gagal menyalakan aplikasi. Cuplikan log API:"
    & $dockerCli compose logs --tail 80 backend
    throw "docker compose gagal."
  }
  $url = if ($port -eq 80) { "http://localhost/" } else { "http://localhost:$port/" }
  Start-Process $url
  return $url
}

try {
  Request-Admin

  if (-not [Environment]::Is64BitOperatingSystem) {
    throw "Windows 32-bit tidak bisa menjalankan Docker Desktop."
  }

  Write-Host ""
  Write-Host "Xentrix - Start Server" -ForegroundColor Green
  Write-Host "Folder: $Root"
  $versionFile = Join-Path $Root "VERSION"
  if (Test-Path $versionFile) {
    $appVersion = (Get-Content $versionFile -Raw).Trim()
    if ($appVersion) {
      Write-Host "Versi: $appVersion"
    }
  }

  $cs = Get-CimInstance Win32_ComputerSystem
  $cpu = Get-CimInstance Win32_Processor | Select-Object -First 1
  if (-not $cs.HypervisorPresent -and $cpu -and $cpu.VirtualizationFirmwareEnabled -eq $false) {
    throw "Virtualisasi BIOS belum nyala (Intel VT-x / AMD-V). Nyalakan di BIOS, simpan, lalu klik Xentrix.bat lagi."
  }

  $machineId = Get-WindowsMachineGuid

  New-Item -ItemType Directory -Force -Path $InstallerDir | Out-Null
  Enable-WslWindowsFeatures
  Install-WslEngine
  Install-DockerEngine

  & powercfg.exe /change standby-timeout-ac 0 | Out-Null
  & powercfg.exe /change hibernate-timeout-ac 0 | Out-Null

  $dockerCli = Wait-DockerReady
  Initialize-EnvFile
  $port = Get-HttpPort
  $envFile = Join-Path $Root ".env"
  Set-DotEnvValue $envFile "MOTOKREDIT_HTTP_PORT" "$port"
  Set-DotEnvValue $envFile "MOTOKREDIT_MACHINE_ID" $machineId
  Write-Info "Identitas mesin lisensi disimpan di .env."
  Open-Firewall $port
  $url = Start-App $dockerCli $port

  Write-Host ""
  Write-Host "Xentrix berjalan." -ForegroundColor Green
  if (Test-Path $versionFile) {
    $runningVersion = (Get-Content $versionFile -Raw).Trim()
    if ($runningVersion) {
      Write-Host "Versi: $runningVersion"
    }
  }
  Write-Host "Di PC ini: $url"
  Write-Host "Dari PC lain: http://IP-PC-ini$(if ($port -ne 80) { ':' + $port })/"
  Write-Host "Login awal: admin / Admin@123"
  Write-Host "Ganti password itu dari dalam aplikasi."
  Write-Host "Jangan sign out. Kunci layar dengan Win+L."
  Write-Host ""
  Read-Host "Tekan Enter untuk menutup"
  exit 0
} catch {
  Write-Err $_.Exception.Message
  Write-Host ""
  Read-Host "Tekan Enter untuk menutup"
  exit 1
}
