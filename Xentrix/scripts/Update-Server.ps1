#Requires -Version 5.1
<#
  Pembaruan berurutan Xentrix (patch delta).
  Jangan dipakai untuk pasang pertama. Itu Xentrix-init.bat.
#>
param(
  [string]$BatDir = ""
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

$Script:UpdateScriptPath = $MyInvocation.MyCommand.Path
if ([string]::IsNullOrWhiteSpace($Script:UpdateScriptPath) -and $PSCommandPath) {
  $Script:UpdateScriptPath = $PSCommandPath
}

if ([string]::IsNullOrWhiteSpace($BatDir)) {
  $BatDir = Split-Path -Parent $Script:UpdateScriptPath
  if ((Split-Path -Leaf $BatDir) -eq "scripts") {
    $BatDir = Split-Path -Parent $BatDir
  }
} else {
  $BatDir = $BatDir.Trim().Trim('"').TrimEnd('\', '/')
}

$Script:DefaultInstall = "C:\Xentrix"
$Script:HttpPort = 1818

function Write-Step($text) {
  Write-Host ""
  Write-Host "=== $text ===" -ForegroundColor Cyan
}
function Write-Info($text) { Write-Host $text }
function Write-Warn($text) { Write-Host $text -ForegroundColor Yellow }
function Write-Err($text) { Write-Host $text -ForegroundColor Red }

function Test-InstallRoot($path) {
  if ([string]::IsNullOrWhiteSpace($path)) { return $false }
  return (Test-Path -LiteralPath (Join-Path $path "docker-compose.yml"))
}

function Resolve-InstallRoot {
  if (Test-InstallRoot $BatDir) { return (Resolve-Path -LiteralPath $BatDir).Path }
  $parent = Split-Path -Parent $BatDir
  if (Test-InstallRoot $parent) { return (Resolve-Path -LiteralPath $parent).Path }
  # Patch di C:\Xentrix\updates\1.0.6
  $grand = if ($parent) { Split-Path -Parent $parent } else { $null }
  if ($grand -and (Test-InstallRoot $grand) -and ((Split-Path -Leaf $parent) -eq "updates")) {
    return (Resolve-Path -LiteralPath $grand).Path
  }
  if (Test-InstallRoot $Script:DefaultInstall) {
    return (Resolve-Path -LiteralPath $Script:DefaultInstall).Path
  }
  throw "Folder instalasi Xentrix tidak ditemukan. Cek folder tempat Xentrix-update.bat, lalu $Script:DefaultInstall."
}

function Read-JsonFile($path) {
  $raw = Get-Content -LiteralPath $path -Raw -Encoding UTF8
  return $raw | ConvertFrom-Json
}

function Get-EnvValue($installRoot, $key) {
  $envFile = Join-Path $installRoot ".env"
  if (-not (Test-Path -LiteralPath $envFile)) { return "" }
  foreach ($line in (Get-Content -LiteralPath $envFile -ErrorAction SilentlyContinue)) {
    if ($line -match ("^" + [regex]::Escape($key) + "=(.*)$")) {
      return ([string]$Matches[1]).Trim()
    }
  }
  return ""
}

function Set-DotEnvValue($file, $key, $value) {
  $lines = @()
  if (Test-Path -LiteralPath $file) {
    $lines = Get-Content -LiteralPath $file -ErrorAction SilentlyContinue
  }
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
  $out | Set-Content -LiteralPath $file -Encoding ASCII
}

function Get-InstalledVersion($installRoot) {
  $fromEnv = Get-EnvValue $installRoot "MOTOKREDIT_INSTALLED_VERSION"
  if (-not [string]::IsNullOrWhiteSpace($fromEnv)) { return $fromEnv.Trim() }
  $versionFile = Join-Path $installRoot "VERSION"
  if (Test-Path -LiteralPath $versionFile) {
    return (Get-Content -LiteralPath $versionFile -Raw).Trim()
  }
  return ""
}

function Test-ManifestNear($dir) {
  if ([string]::IsNullOrWhiteSpace($dir)) { return $false }
  $man = Join-Path $dir "manifest.json"
  $payload = Join-Path $dir "payload"
  return ((Test-Path -LiteralPath $man) -and (Test-Path -LiteralPath $payload))
}

function Find-PatchRoot($installRoot) {
  if (Test-ManifestNear $BatDir) {
    return (Resolve-Path -LiteralPath $BatDir).Path
  }
  $updatesInBat = Join-Path $BatDir "updates"
  if (Test-Path -LiteralPath $updatesInBat) {
    $hit = Get-ChildItem -LiteralPath $updatesInBat -Directory -ErrorAction SilentlyContinue |
      Where-Object { Test-ManifestNear $_.FullName } |
      Sort-Object Name -Descending |
      Select-Object -First 1
    if ($hit) { return $hit.FullName }
  }
  $updates = Join-Path $installRoot "updates"
  if (Test-Path -LiteralPath $updates) {
    $hit = Get-ChildItem -LiteralPath $updates -Directory -ErrorAction SilentlyContinue |
      Where-Object { Test-ManifestNear $_.FullName } |
      Sort-Object Name -Descending |
      Select-Object -First 1
    if ($hit) { return $hit.FullName }
  }
  throw @"
Tidak menemukan paket patch (manifest.json + folder payload).
Letakkan patch di:
  $installRoot\updates\<versi>\
atau jalankan Xentrix-update.bat dari dalam folder patch yang berisi manifest.json dan payload\.
"@
}

function Ensure-UpdateTools($installRoot, $patchRoot) {
  $destBat = Join-Path $installRoot "Xentrix-update.bat"
  $destPs1Dir = Join-Path $installRoot "scripts"
  $destPs1 = Join-Path $destPs1Dir "Update-Server.ps1"
  New-Item -ItemType Directory -Force -Path $destPs1Dir | Out-Null

  $srcBatCandidates = @(
    (Join-Path $patchRoot "Xentrix-update.bat"),
    (Join-Path $BatDir "Xentrix-update.bat"),
    $destBat
  ) | Where-Object { $_ -and (Test-Path -LiteralPath $_) } | Select-Object -First 1

  if ($Script:UpdateScriptPath -and (Test-Path -LiteralPath $Script:UpdateScriptPath)) {
    Copy-Item -LiteralPath $Script:UpdateScriptPath -Destination $destPs1 -Force
  }

  if ($srcBatCandidates) {
    Copy-Item -LiteralPath $srcBatCandidates -Destination $destBat -Force
  }

  # Salin juga Update-Server.ps1 dari patch bila ada
  $patchPs1 = Join-Path $patchRoot "scripts\Update-Server.ps1"
  if (Test-Path -LiteralPath $patchPs1) {
    Copy-Item -LiteralPath $patchPs1 -Destination $destPs1 -Force
  }
  $patchPs1Flat = Join-Path $patchRoot "Update-Server.ps1"
  if (Test-Path -LiteralPath $patchPs1Flat) {
    Copy-Item -LiteralPath $patchPs1Flat -Destination $destPs1 -Force
  }
}

function Convert-ToWindowsRelativePath($path) {
  # PowerShell 5.1 Join-Path menolak '/' dan ':' di child path
  # ("Illegal characters in path"). Pakai '\' saja.
  $n = ([string]$path).Replace('/', '\').Trim().TrimStart('\')
  if ($n -match '[<>:"|?*]' -or $n -match '[\x00-\x1F]') {
    throw "Path patch mengandung karakter yang tidak boleh dipakai di Windows: $n"
  }
  return $n
}

function Join-WindowsPath($parent, $child) {
  $base = ([string]$parent).Replace('/', '\').TrimEnd('\')
  $rel = Convert-ToWindowsRelativePath $child
  if ([string]::IsNullOrWhiteSpace($rel)) { return $base }
  return ($base + '\' + $rel)
}

function Test-PathDenied($relativePath) {
  $n = $relativePath -replace '/', '\'
  $n = $n.TrimStart('\')
  if ($n -eq '.env') { return $true }
  if ($n -like '.env\*') { return $true }
  if ($n -eq 'installers' -or $n -like 'installers\*') { return $true }
  if ($n -like 'updates\*') { return $true }
  return $false
}

function Copy-Payload($payloadRoot, $installRoot) {
  $distPayload = Join-Path $payloadRoot "app\web\dist"
  if (Test-Path -LiteralPath $distPayload) {
    $destDist = Join-Path $installRoot "app\web\dist"
    if (Test-Path -LiteralPath $destDist) {
      Remove-Item -LiteralPath $destDist -Recurse -Force
    }
  }
  $files = Get-ChildItem -LiteralPath $payloadRoot -Recurse -File -Force -ErrorAction Stop
  $copiedRels = @()
  $skipped = 0
  $payloadBase = $payloadRoot.TrimEnd('\', '/')
  foreach ($file in $files) {
    if (-not $file.FullName.StartsWith($payloadBase, [System.StringComparison]::OrdinalIgnoreCase)) {
      throw "Berkas patch berada di luar folder payload: $($file.FullName)"
    }
    $rel = Convert-ToWindowsRelativePath $file.FullName.Substring($payloadBase.Length)
    if (Test-PathDenied $rel) {
      Write-Warn "Lewati (dilindungi): $rel"
      $skipped++
      continue
    }
    $dest = Join-WindowsPath $installRoot $rel
    $destDir = Split-Path -Parent $dest
    if (-not (Test-Path -LiteralPath $destDir)) {
      [System.IO.Directory]::CreateDirectory($destDir) | Out-Null
    }
    Copy-Item -LiteralPath $file.FullName -Destination $dest -Force
    $copiedRels += $rel
  }
  Write-Info "File disalin: $($copiedRels.Count). Dilewati: $skipped."
  return @($copiedRels)
}

function Refresh-Path {
  $env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" +
    [Environment]::GetEnvironmentVariable("Path", "User")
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

function Wait-DockerReady {
  Write-Step "Menyalakan Docker Desktop"
  Refresh-Path
  $exe = Get-DockerDesktopExe
  if (-not $exe) {
    throw "Docker Desktop tidak ditemukan. Pasang dulu dengan Xentrix-init.bat."
  }
  if (-not (Get-Process -Name "Docker Desktop" -ErrorAction SilentlyContinue)) {
    Start-Process -FilePath $exe
  }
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
  throw "Docker Desktop belum Running setelah 5 menit."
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
      throw "Image $($pair.Image) belum ada dan images\$($pair.Tar) tidak ditemukan. Update tidak mengunduh image dari internet."
    }
    Import-ImageTar $dockerCli $tar
  }
}

function Invoke-Rebuild($installRoot, $dockerCli, $copiedRels) {
  Write-Step "Memasang aplikasi"
  Write-Info "Jar dan tampilan sudah dibangun di paket. PC ini tidak mengunduh. Data database dan upload tidak dihapus."
  Set-Location -LiteralPath $installRoot
  foreach ($rel in @($copiedRels)) {
    if ([string]::IsNullOrWhiteSpace([string]$rel)) { continue }
    $norm = ([string]$rel) -replace '/', '\'
    if ($norm -match '(?i)^images\\.+\.tar$') {
      Import-ImageTar $dockerCli (Join-WindowsPath $installRoot $norm)
    }
  }
  Import-MissingBundledImages $dockerCli $installRoot
  $env:COMPOSE_PROGRESS = "plain"
  & $dockerCli compose --progress=plain build
  if ($LASTEXITCODE -ne 0) {
    throw "Gagal menyusun aplikasi dari jar lokal. Tidak ada unduhan."
  }
  & $dockerCli compose --progress=plain up -d --pull never --wait --wait-timeout 1200
  if ($LASTEXITCODE -ne 0) {
    Write-Err "Build/update gagal. Cuplikan log API:"
    & $dockerCli compose logs --tail 80 backend
    throw "docker compose gagal saat pembaruan."
  }
}

function Remove-PatchFolderSafe($patchRoot, $installRoot) {
  $patchFull = (Resolve-Path -LiteralPath $patchRoot).Path.TrimEnd('\')
  $installFull = (Resolve-Path -LiteralPath $installRoot).Path.TrimEnd('\')
  if ($patchFull -eq $installFull) {
    Write-Warn "Patch berada di root instalasi. Tidak dihapus otomatis (hapus manifest/payload manual bila perlu)."
    return
  }
  $updates = Join-Path $installFull "updates"
  $underUpdates = $patchFull.StartsWith($updates + '\', [System.StringComparison]::OrdinalIgnoreCase)
  $looksLikePatchOnly = (Test-Path -LiteralPath (Join-Path $patchFull "manifest.json")) -and
    (Test-Path -LiteralPath (Join-Path $patchFull "payload")) -and
    -not (Test-Path -LiteralPath (Join-Path $patchFull "docker-compose.yml"))
  if (-not ($underUpdates -or $looksLikePatchOnly)) {
    Write-Warn "Folder patch tidak dihapus otomatis (lokasi tidak dikenali sebagai updates\ atau patch murni)."
    return
  }
  Write-Info "Menghapus folder patch: $patchFull"
  Remove-Item -LiteralPath $patchFull -Recurse -Force -ErrorAction Stop
}

try {
  Write-Host ""
  Write-Host "Xentrix - Pembaruan" -ForegroundColor Green
  Write-Host "Folder bat: $BatDir"

  $installRoot = Resolve-InstallRoot
  Write-Info "Instalasi: $installRoot"

  if (-not (Test-Path -LiteralPath (Join-Path $installRoot ".env"))) {
    throw "Berkas .env belum ada. Pasang dulu dengan Xentrix-init.bat (bukan update)."
  }

  $patchRoot = Find-PatchRoot $installRoot
  Write-Info "Paket patch: $patchRoot"

  $manifestPath = Join-Path $patchRoot "manifest.json"
  $manifest = Read-JsonFile $manifestPath
  $to = [string]$manifest.to
  if ([string]::IsNullOrWhiteSpace($to)) {
    throw "manifest.json wajib punya field ""to"" (versi tujuan)."
  }
  $to = $to.Trim()

  $fromList = @()
  if ($null -ne $manifest.from) {
    if ($manifest.from -is [string]) {
      $fromList = @($manifest.from.Trim())
    } else {
      $fromList = @($manifest.from | ForEach-Object { ([string]$_).Trim() } | Where-Object { $_ })
    }
  }
  if ($fromList.Count -eq 0) {
    throw "manifest.json wajib punya field ""from"" (versi asal yang diizinkan)."
  }

  $current = Get-InstalledVersion $installRoot
  if ([string]::IsNullOrWhiteSpace($current)) {
    throw "Versi terpasang tidak terbaca. Pastikan VERSION atau MOTOKREDIT_INSTALLED_VERSION ada."
  }

  Write-Host "Versi sekarang: $current"
  Write-Host "Versi tujuan  : $to"
  Write-Host "Dari (izin)   : $($fromList -join ', ')"

  if ($current -eq $to) {
    Write-Info "Sudah versi $to. Tidak ada yang diubah."
    Remove-PatchFolderSafe $patchRoot $installRoot
    exit 0
  }

  if ($fromList -notcontains $current) {
    throw @"
Versi terpasang ($current) tidak cocok untuk patch ini.
Patch ini hanya untuk: $($fromList -join ', ') -> $to.
Jika perlu loncat versi, pakai paket penuh + Xentrix-init.bat (bukan update berurutan).
"@
  }

  Ensure-UpdateTools $installRoot $patchRoot

  Write-Step "Menyalin file patch"
  $payloadRoot = (Resolve-Path -LiteralPath (Join-Path $patchRoot "payload")).Path
  $copied = @(Copy-Payload $payloadRoot $installRoot)

  $versionOut = Join-Path $installRoot "VERSION"
  Set-Content -LiteralPath $versionOut -Value $to -Encoding ASCII
  $appVersion = Join-Path $installRoot "backend\src\main\resources\app.version"
  if (Test-Path -LiteralPath (Split-Path -Parent $appVersion)) {
    Set-Content -LiteralPath $appVersion -Value $to -Encoding ASCII
  }

  $dockerCli = Wait-DockerReady
  Invoke-Rebuild $installRoot $dockerCli $copied

  $envFile = Join-Path $installRoot ".env"
  Set-DotEnvValue $envFile "MOTOKREDIT_INSTALLED_VERSION" $to

  Write-Step "Membersihkan patch"
  Remove-PatchFolderSafe $patchRoot $installRoot

  $url = if ($Script:HttpPort -eq 80) { "http://localhost/" } else { "http://localhost:$($Script:HttpPort)/" }
  try { Start-Process $url } catch {}

  Write-Host ""
  Write-Host "Pembaruan berhasil: $current -> $to" -ForegroundColor Green
  Write-Host "Selanjutnya nyalakan lewat ikon Xentrix di Desktop."
  Write-Host "Jangan pakai Xentrix-init.bat untuk update rutin."
  exit 0
} catch {
  Write-Err $_.Exception.Message
  Write-Host ""
  Write-Host "Pembaruan gagal. Folder patch tidak dihapus." -ForegroundColor Yellow
  exit 1
}
