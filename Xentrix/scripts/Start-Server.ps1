#Requires -Version 5.1
param(
  [switch]$Daily,
  [string]$InstallerDesktop,
  [string]$InstallerUser
)

if ([string]::IsNullOrWhiteSpace($InstallerDesktop)) {
  $InstallerDesktop = [Environment]::GetFolderPath("Desktop")
} else {
  $InstallerDesktop = $InstallerDesktop.Trim()
}
if ([string]::IsNullOrWhiteSpace($InstallerUser)) {
  $InstallerUser = [string]$env:USERNAME
} else {
  $InstallerUser = $InstallerUser.Trim()
}

$ErrorActionPreference = "Continue"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$Root = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path (Join-Path $Root "docker-compose.yml"))) {
  $Root = $PSScriptRoot
}
Set-Location $Root
$Script:XentrixHttpPort = 1818
$InstallerDir = Join-Path $Root "installers"
$WslMsiName = "wsl.3.0.3.0.x64.msi"
$DockerExeName = "Docker Desktop Installer.exe"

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
  $bat = Join-Path $Root "Xentrix-init.bat"
  $argLine = '"' + $InstallerDesktop + '" "' + $InstallerUser + '"'
  Start-Process -FilePath $bat -Verb RunAs -ArgumentList $argLine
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
  $bat = Join-Path $Root "Xentrix-init.bat"
  New-Item -Path "HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce" -Force | Out-Null
  Set-ItemProperty -Path "HKCU:\Software\Microsoft\Windows\CurrentVersion\RunOnce" -Name "XentrixStartServer" -Value "`"$bat`""
  Write-Warn $alasan
  Write-Warn "Windows akan restart dalam 20 detik. Setelah login, klik Xentrix-init.bat lagi jika tidak terbuka sendiri."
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

  $msi = Find-File $InstallerDir @($WslMsiName, "wsl*.x64.msi", "wsl*.msi")
  if (-not $msi) {
    throw "WSL belum terpasang. Taruh $WslMsiName di folder installers, lalu klik Xentrix-init.bat lagi. Init tidak mengunduh dari internet."
  }
  Write-Info "Memasang $msi ..."
  $p = Start-Process -FilePath "msiexec.exe" -Wait -PassThru -ArgumentList @("/i", "`"$msi`"", "/qn", "/norestart")
  if ($p.ExitCode -notin 0, 1641, 3010) {
    throw "Pemasang WSL gagal (kode $($p.ExitCode))."
  }
  if ($p.ExitCode -in 1641, 3010 -or (Test-RebootPending)) {
    Request-Reboot "WSL sudah dipasang. Restart diperlukan sekali lagi."
  }

  Invoke-WslSafe @("--set-default-version", "2")
  if (-not (Test-ModernWsl)) {
    if (Test-RebootPending) {
      Request-Reboot "WSL terpasang tapi belum aktif. Restart diperlukan."
    }
    Write-Warn "WSL belum menjawab --version. Lanjut memasang Docker. Kalau Docker gagal, restart PC lalu klik Xentrix-init.bat lagi."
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
  $known = @(
    "$env:ProgramFiles\Docker\Docker\resources\bin\docker.exe",
    "$env:LOCALAPPDATA\Programs\DockerDesktop\resources\bin\docker.exe",
    "$env:LOCALAPPDATA\Programs\Docker\Docker\resources\bin\docker.exe"
  ) | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
  if ($known) { return $known }
  $fromPath = Get-Command docker.exe -ErrorAction SilentlyContinue
  if ($fromPath) { return $fromPath.Source }
  return $null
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
    throw "Docker Desktop belum terpasang. Taruh '$DockerExeName' di folder installers, lalu klik Xentrix-init.bat lagi. Init tidak mengunduh dari internet."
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

  Add-InstallerToDockerUsers
  Refresh-Path

  if (-not (Get-DockerDesktopExe)) {
    if (Test-RebootPending -or $p.ExitCode -eq 3010) {
      Request-Reboot "Docker Desktop sudah dipasang. Restart diperlukan."
    }
    throw "Docker Desktop terpasang tapi aplikasinya belum ketemu. Restart PC, lalu klik Xentrix-init.bat lagi."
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
  throw "Docker Desktop belum Running setelah 5 menit. Buka Docker Desktop sampai status Running, lalu klik Xentrix-init.bat lagi."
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

function Get-XentrixHttpPort {
  return $Script:XentrixHttpPort
}

function Format-XentrixUrl($hostPart, $port) {
  if ($port -eq 80) { return "http://${hostPart}/" }
  return "http://${hostPart}:$port/"
}

function Test-PortListening($port) {
  try {
    return [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)
  } catch {
    $n = & netstat.exe -ano
    return [bool]($n | Select-String -Pattern (":$port\s+.*LISTENING"))
  }
}

function Get-PortListenerPids($port) {
  $pids = @()
  try {
    $pids = @(
      Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
      Select-Object -ExpandProperty OwningProcess -Unique
    )
  } catch {
    $pids = @()
  }
  if ($pids.Count -gt 0) { return $pids }
  $lines = & netstat.exe -ano 2>$null
  foreach ($line in $lines) {
    if ($line -notmatch "LISTENING") { continue }
    if ($line -match ":$port\s+.*LISTENING\s+(\d+)\s*$") {
      $pids += [int]$Matches[1]
    }
  }
  return @($pids | Select-Object -Unique)
}

function Release-HttpPort($port, $dockerCli) {
  if ($dockerCli) {
    & $dockerCli stop motokredit-web 2>$null | Out-Null
    Start-Sleep -Seconds 2
  }
  if (-not (Test-PortListening $port)) { return }

  Write-Warn "Port $port masih terikat. Mencoba melepaskan..."
  foreach ($procId in (Get-PortListenerPids $port)) {
    if ($procId -le 4) { continue }
    $proc = Get-Process -Id $procId -ErrorAction SilentlyContinue
    if (-not $proc) { continue }
    $name = $proc.ProcessName
    if ($name -match '^(System|Idle|csrss|lsass|wininit|services)$') { continue }
    if ($name -match '^(com\.docker\.backend|docker|wslrelay|vpnkit)$') {
      if ($dockerCli) {
        & $dockerCli rm -f motokredit-web 2>$null | Out-Null
      }
      continue
    }
    Write-Warn "Menghentikan $name (PID $procId) yang memakai port $port..."
    Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
  }
  Start-Sleep -Seconds 2
  if (Test-PortListening $port) {
    Write-Warn "Port $port masih dipakai. compose akan dicoba ulang; tutup aplikasi lain di port ini jika gagal."
  }
}

function Set-XentrixHttpPortInEnv {
  $envFile = Join-Path $Root ".env"
  $port = Get-XentrixHttpPort
  Set-DotEnvValue $envFile "MOTOKREDIT_HTTP_PORT" "$port"
  return $port
}

function Open-Firewall($port) {
  $name = "Xentrix HTTP"
  $existing = Get-NetFirewallRule -DisplayName $name -ErrorAction SilentlyContinue
  if ($existing) {
    Set-NetFirewallRule -DisplayName $name -Enabled True -Action Allow | Out-Null
    # Set-NetFirewallPortFilter has no -AssociatedNetFirewallRule parameter.
    # The rule must arrive through the pipeline.
    $existing | Get-NetFirewallPortFilter | Set-NetFirewallPortFilter -Protocol TCP -LocalPort $port | Out-Null
    return
  }
  New-NetFirewallRule -DisplayName $name -Direction Inbound -Protocol TCP -LocalPort $port -Action Allow | Out-Null
}

function Get-ExistingAppContainers($dockerCli) {
  $wanted = @("motokredit-db", "motokredit-api", "motokredit-web")
  $names = @()
  try {
    $names = & $dockerCli ps -a --format "{{.Names}}" 2>$null
  } catch {
    $names = @()
  }
  if (-not $names) { return @() }
  return @($names | Where-Object { $wanted -contains $_ })
}

function Get-ExistingAppVolumes($dockerCli) {
  $vols = @()
  try {
    $vols = & $dockerCli volume ls -q 2>$null
  } catch {
    $vols = @()
  }
  if (-not $vols) { return @() }
  return @($vols | Where-Object { $_ -match '(^|_)motokredit_(pgdata|uploads|audit|backups)$' })
}

function Remove-ExistingAppData($dockerCli) {
  Write-Info "Menghapus container dan volume lama..."
  Set-Location $Root
  & $dockerCli compose down -v --remove-orphans 2>&1 | Out-Host

  foreach ($name in @("motokredit-db", "motokredit-api", "motokredit-web")) {
    & $dockerCli rm -f $name 2>$null | Out-Null
  }

  foreach ($vol in (Get-ExistingAppVolumes $dockerCli)) {
    Write-Info "Menghapus volume: $vol"
    & $dockerCli volume rm -f $vol 2>&1 | Out-Host
  }
}

function Confirm-FreshInstall($dockerCli) {
  $containers = @(Get-ExistingAppContainers $dockerCli)
  $volumes = @(Get-ExistingAppVolumes $dockerCli)
  if ($containers.Count -eq 0 -and $volumes.Count -eq 0) { return }

  Write-Host ""
  Write-Warn "Ditemukan instalasi/data lama:"
  if ($containers.Count -gt 0) {
    Write-Warn ("  Container: " + ($containers -join ", "))
  }
  if ($volumes.Count -gt 0) {
    Write-Warn ("  Volume: " + ($volumes -join ", "))
  }
  Write-Warn "Ketik HAPUS jika SEMUA data (database, upload, audit, backup) boleh dihapus dan dibuat ulang dari nol."
  Write-Warn "Ketik N untuk mempertahankan data lama dan melanjutkan pemasangan. Jawaban lain, termasuk Y, juga mempertahankan data."
  $ans = Read-Host "Hapus semua data lama dan mulai baru? (HAPUS/N)"
  if ($ans.Trim() -match '^(?i)HAPUS$') {
    Remove-ExistingAppData $dockerCli
    Write-Info "Data lama sudah dihapus."
  } else {
    Write-Info "Data lama dipertahankan."
  }
}

function Import-ImageTar($dockerCli, $tarPath) {
  Write-Info "Memuat image lokal: $(Split-Path -Leaf $tarPath)"
  & $dockerCli load -i $tarPath
  if ($LASTEXITCODE -ne 0) {
    throw "Gagal memuat $(Split-Path -Leaf $tarPath). Berkas image rusak atau tidak lengkap."
  }
}

function Import-MissingBundledImages($dockerCli, $installRoot) {
  $pairs = @(
    @{ Tar = "postgres-16.tar"; Image = "postgres:16" },
    @{ Tar = "xentrix-backend-runtime.tar"; Image = "xentrix-backend-runtime:offline" },
    @{ Tar = "xentrix-web-runtime.tar"; Image = "xentrix-web-runtime:offline" }
  )
  foreach ($pair in $pairs) {
    & $dockerCli image inspect $pair.Image 2>$null | Out-Null
    if ($LASTEXITCODE -eq 0) { continue }
    $tar = Join-Path $installRoot ("images\" + $pair.Tar)
    if (-not (Test-Path -LiteralPath $tar)) {
      throw "Image $($pair.Image) belum ada dan images\$($pair.Tar) tidak ditemukan. Init tidak mengunduh image dari internet."
    }
    Import-ImageTar $dockerCli $tar
    & $dockerCli image inspect $pair.Image 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
      throw "Setelah memuat $($pair.Tar), image $($pair.Image) tetap tidak ada."
    }
  }
}

function Start-OfflineCompose($dockerCli) {
  $env:COMPOSE_PROGRESS = "plain"
  & $dockerCli compose --progress=plain build --pull never
  if ($LASTEXITCODE -ne 0) {
    throw "Gagal menyusun aplikasi dari jar lokal. Tidak ada unduhan."
  }
  & $dockerCli compose --progress=plain up -d --pull never --wait --wait-timeout 1200
  if ($LASTEXITCODE -ne 0) {
    Write-Err "Gagal menyalakan aplikasi. Cuplikan log API:"
    & $dockerCli compose logs --tail 80 backend
    throw "docker compose gagal."
  }
}

function Start-App($dockerCli, $port) {
  Write-Step "Menyalakan Xentrix"
  Write-Info "Image, jar, dan tampilan diambil dari paket ini. PC tidak mengunduh Maven, npm, atau image."
  Write-Info "HTTP selalu memakai port $port (PC lain: http://IP-PC-server:$port/)."
  Set-Location $Root
  Release-HttpPort $port $dockerCli
  Confirm-FreshInstall $dockerCli
  Import-MissingBundledImages $dockerCli $Root
  Start-OfflineCompose $dockerCli
  $url = Format-XentrixUrl "localhost" $port
  Start-Process $url
  return $url
}

function Get-EnvValue($key) {
  $envFile = Join-Path $Root ".env"
  if (-not (Test-Path $envFile)) { return "" }
  foreach ($line in (Get-Content -Path $envFile -ErrorAction SilentlyContinue)) {
    if ($line -match ("^" + [regex]::Escape($key) + "=(.*)$")) {
      return ([string]$Matches[1]).Trim()
    }
  }
  return ""
}

function Get-PackageVersion {
  $versionFile = Join-Path $Root "VERSION"
  if (-not (Test-Path $versionFile)) { return "" }
  return (Get-Content $versionFile -Raw).Trim()
}

function Test-InstalledVersionCurrent {
  $packageVersion = Get-PackageVersion
  if ([string]::IsNullOrWhiteSpace($packageVersion)) { return $false }
  return ((Get-EnvValue "MOTOKREDIT_INSTALLED_VERSION") -eq $packageVersion)
}

function Add-InstallerToDockerUsers {
  if ([string]::IsNullOrWhiteSpace($InstallerUser)) { return }
  & net.exe localgroup docker-users $InstallerUser /add 2>&1 | Out-Null
}

function Assert-SupportedWindows {
  $need = "Perlu Windows 10 22H2 64-bit (Pro, Enterprise, atau Education) atau Windows 11."
  if (-not [Environment]::Is64BitOperatingSystem) {
    throw "Sistem ini tidak didukung. $need"
  }
  $build = 0
  $product = ""
  $edition = ""
  try {
    $cv = Get-ItemProperty -Path "HKLM:\SOFTWARE\Microsoft\Windows NT\CurrentVersion"
    [void][int]::TryParse([string]$cv.CurrentBuildNumber, [ref]$build)
    $product = [string]$cv.ProductName
    $edition = [string]$cv.EditionID
  } catch {
    $build = 0
  }
  if ($build -lt 19045) {
    throw "Sistem ini tidak didukung. $need"
  }
  $isWin10Home = ($build -lt 22000) -and (
    ($product -match "Home") -or ($edition -match "^(Core|CoreSingleLanguage|CoreCountrySpecific)$")
  )
  if ($isWin10Home) {
    Write-Warn "Windows 10 Home terdeteksi. Yang disarankan: Windows 10 22H2 64-bit (Pro, Enterprise, atau Education) atau Windows 11."
  }
}

function Write-AsciiFile($path, $text) {
  $enc = New-Object System.Text.ASCIIEncoding
  [System.IO.File]::WriteAllText($path, $text, $enc)
}

function Write-DesktopLauncher {
  $appBat = Join-Path $Root "Xentrix.bat"
  $desktopLnk = Join-Path $InstallerDesktop "Xentrix.lnk"
  $legacyDesktopBat = Join-Path $InstallerDesktop "Xentrix.bat"
  $legacyFallback = Join-Path $Root "Jalankan-Xentrix.bat"
  $iconFile = Join-Path $Root "assets\logo.ico"
  $lines = @(
    "@echo off",
    ("cd /d `"{0}`"" -f $Root),
    ("powershell -NoProfile -ExecutionPolicy Bypass -File `"{0}\scripts\Start-Server.ps1`" -Daily" -f $Root),
    "if errorlevel 1 pause"
  )
  $text = ($lines -join "`r`n") + "`r`n"

  $batOk = $false
  try {
    Write-AsciiFile $appBat $text
    $batOk = $true
  } catch {
    Write-Warn "Gagal menulis Xentrix.bat di folder aplikasi ($appBat)."
  }

  # Bersihkan peluncur lama agar Desktop hanya shortcut ber-icon.
  foreach ($old in @($legacyDesktopBat, $legacyFallback)) {
    if (Test-Path -LiteralPath $old) {
      try { Remove-Item -LiteralPath $old -Force -ErrorAction Stop } catch {}
    }
  }

  $desktopOk = $false
  if (-not $batOk) {
    Write-Warn "Shortcut Desktop tidak dibuat karena Xentrix.bat di folder aplikasi gagal ditulis."
    return $false
  }

  try {
    if ([string]::IsNullOrWhiteSpace($InstallerDesktop)) {
      throw "Folder Desktop kosong."
    }
    if (-not (Test-Path -LiteralPath $InstallerDesktop)) {
      throw "Folder Desktop tidak ditemukan: $InstallerDesktop"
    }
    $Wsh = New-Object -ComObject WScript.Shell
    $sc = $Wsh.CreateShortcut($desktopLnk)
    $sc.TargetPath = $appBat
    $sc.WorkingDirectory = $Root
    $sc.WindowStyle = 1
    $sc.Description = "Xentrix"
    if (Test-Path -LiteralPath $iconFile) {
      $sc.IconLocation = "$iconFile,0"
    } else {
      Write-Warn "Icon tidak ditemukan: $iconFile. Shortcut tetap dibuat tanpa icon kustom."
    }
    $sc.Save()
    $desktopOk = $true
  } catch {
    Write-Warn "Gagal menulis Xentrix.lnk di Desktop ($desktopLnk)."
    Write-Warn "Peluncur cadangan: klik Xentrix.bat di folder aplikasi."
  }

  if ($desktopOk) {
    Write-Info "Peluncur Desktop: $desktopLnk"
  }
  Write-Info "Peluncur folder aplikasi: $appBat"
  return $desktopOk
}

function Test-DockerAccessDenied($cli) {
  $out = & $cli info 2>&1 | Out-String
  if ($LASTEXITCODE -eq 0) { return $false }
  return ($out -match "(?i)access is denied|akses ditolak|permission denied")
}

function Test-HttpUp($url) {
  try {
    $req = [System.Net.HttpWebRequest]::Create($url)
    $req.Method = "GET"
    $req.Timeout = 1500
    $req.AllowAutoRedirect = $true
    $resp = $req.GetResponse()
    try { $resp.Close() } catch {}
    return $true
  } catch [System.Net.WebException] {
    $resp = $_.Exception.Response
    if ($resp) {
      try { $resp.Close() } catch {}
      return $true
    }
    return $false
  } catch {
    return $false
  }
}

function Start-Daily {
  Write-Host ""
  Write-Host "Xentrix" -ForegroundColor Green
  $compose = Join-Path $Root "docker-compose.yml"
  $envFile = Join-Path $Root ".env"
  if (-not (Test-Path $compose) -or -not (Test-Path $envFile)) {
    throw "Berkas pemasangan belum lengkap. Jalankan Xentrix-init.bat di C:\Xentrix."
  }

  Refresh-Path
  $probe = Get-DockerCli
  if (-not $probe -or (Test-DockerAccessDenied $probe)) {
    throw "Docker belum bisa dipakai oleh akun ini. Keluar lalu masuk Windows sekali, lalu klik Xentrix di Desktop."
  }

  try {
    $dockerCli = Wait-DockerReady
  } catch {
    $again = Get-DockerCli
    if ($again -and (Test-DockerAccessDenied $again)) {
      throw "Docker belum bisa dipakai oleh akun ini. Keluar lalu masuk Windows sekali, lalu klik Xentrix di Desktop."
    }
    throw
  }
  Set-Location $Root
  $port = Set-XentrixHttpPortInEnv
  Release-HttpPort $port $dockerCli
  & $dockerCli compose up -d --pull never
  if ($LASTEXITCODE -ne 0) {
    Release-HttpPort $port $dockerCli
    & $dockerCli compose up -d --pull never --force-recreate web
  }
  if ($LASTEXITCODE -ne 0) {
    throw "Gagal menyalakan Xentrix. Jalankan Xentrix-init.bat di C:\Xentrix."
  }

  $url = Format-XentrixUrl "localhost" $port

  Write-Info "Menunggu halaman Xentrix..."
  $ready = $false
  $deadline = (Get-Date).AddMinutes(2)
  while ((Get-Date) -lt $deadline) {
    if (Test-HttpUp $url) { $ready = $true; break }
    Start-Sleep -Seconds 2
  }
  if (-not $ready) {
    Write-Warn "Halaman belum menjawab dalam 2 menit. Browser tetap dibuka."
  }
  Start-Process $url
  Write-Host ""
  Write-Host "Xentrix berjalan." -ForegroundColor Green
  Write-Host "Di PC ini: $url"
  Write-Host "Dari PC lain: $(Format-XentrixUrl 'IP-PC-ini' $port)"
  Write-Host ""
  Read-Host "Tekan Enter untuk menutup"
}

try {
  if ($Daily) {
    Start-Daily
    exit 0
  }

  Request-Admin
  Assert-SupportedWindows

  $packageVersion = Get-PackageVersion
  $installedVersion = Get-EnvValue "MOTOKREDIT_INSTALLED_VERSION"
  if ((Get-DockerDesktopExe) -and
      -not [string]::IsNullOrWhiteSpace($packageVersion) -and
      -not [string]::IsNullOrWhiteSpace($installedVersion) -and
      ($installedVersion -ne $packageVersion)) {
    Write-Warn "Versi terpasang ($installedVersion) berbeda dari paket ($packageVersion)."
    Write-Warn "Untuk update berurutan biasa, tutup jendela ini dan jalankan Xentrix-update.bat."
    Write-Warn "Lanjut init hanya jika Anda sengaja pasang ulang / perbaikan berat / reset."
    Write-Host ""
  }

  if ((Get-DockerDesktopExe) -and (Test-InstalledVersionCurrent)) {
    $desktopLnk = Join-Path $InstallerDesktop "Xentrix.lnk"
    if (Test-Path -LiteralPath $desktopLnk) {
      Start-Daily
      exit 0
    }
    Write-DesktopLauncher | Out-Null
    Write-Host ""
    Write-Info "Xentrix sudah terpasang. Klik Xentrix di Desktop untuk menyalakan."
    Write-Info "Kalau ikon itu tidak ada di Desktop, klik Xentrix.bat di folder aplikasi."
    Write-Info "Jendela ini tidak menyalakan server."
    Read-Host "Tekan Enter untuk menutup"
    exit 0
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
    throw "Virtualisasi BIOS belum nyala (Intel VT-x / AMD-V). Nyalakan di BIOS, simpan, lalu klik Xentrix-init.bat lagi."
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
  $port = Set-XentrixHttpPortInEnv
  $envFile = Join-Path $Root ".env"
  Set-DotEnvValue $envFile "MOTOKREDIT_MACHINE_ID" $machineId
  Write-Info "Identitas mesin lisensi disimpan di .env."
  Open-Firewall $port
  $url = Start-App $dockerCli $port

  $packageVersion = Get-PackageVersion
  if (-not [string]::IsNullOrWhiteSpace($packageVersion)) {
    Set-DotEnvValue $envFile "MOTOKREDIT_INSTALLED_VERSION" $packageVersion
  }
  Add-InstallerToDockerUsers
  Write-DesktopLauncher | Out-Null

  Write-Host ""
  Write-Host "Xentrix berjalan." -ForegroundColor Green
  if (Test-Path $versionFile) {
    $runningVersion = (Get-Content $versionFile -Raw).Trim()
    if ($runningVersion) {
      Write-Host "Versi: $runningVersion"
    }
  }
  Write-Host "Di PC ini: $url"
  Write-Host "Dari PC lain: $(Format-XentrixUrl 'IP-PC-ini' $port)"
  Write-Host "Login awal: admin / Admin@123"
  Write-Host "Ganti password itu dari dalam aplikasi."
  Write-Host "Jangan sign out. Kunci layar dengan Win+L."
  Write-Host "Selanjutnya klik Xentrix di Desktop."
  Write-Host "Update versi berurutan: Xentrix-update.bat. Init hanya untuk pasang baru / perbaikan berat / reset."
  Write-Host ""
  Read-Host "Tekan Enter untuk menutup"
  exit 0
} catch {
  Write-Err $_.Exception.Message
  Write-Host ""
  Read-Host "Tekan Enter untuk menutup"
  exit 1
}
