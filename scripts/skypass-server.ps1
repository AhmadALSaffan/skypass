# Runs Skypass's server (Supabase) on this computer.
#   scripts\skypass-server.ps1          start it and connect the phones/emulators plugged in
#   scripts\skypass-server.ps1 connect  only connect a phone or emulator plugged in later
#   scripts\skypass-server.ps1 stop     stop it; the data is kept
#   scripts\skypass-server.ps1 status   show its address and keys
#   scripts\skypass-server.ps1 public   let anyone with the app use it over the internet (Tailscale Funnel)
#   scripts\skypass-server.ps1 private  close it to the internet again
param([ValidateSet('start', 'connect', 'stop', 'status', 'public', 'private')][string]$Action = 'start')

$root = Split-Path $PSScriptRoot -Parent
$cli = 'supabase@3.8.0'
$network = 'skypass_local'
$dockerBin = "$env:ProgramFiles\Docker\Docker\resources\bin"
if (Test-Path $dockerBin) { $env:Path = "$dockerBin;$env:Path" }

function Test-Docker {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { return $false }
    docker info *> $null
    return $LASTEXITCODE -eq 0
}

function Start-Docker {
    if (Test-Docker) { return }
    $app = "$env:ProgramFiles\Docker\Docker\Docker Desktop.exe"
    if (-not (Test-Path $app)) { throw 'Docker Desktop is not installed. Install it, open it once, then run this again.' }
    Write-Host 'Starting Docker Desktop...'
    Start-Process $app
    $deadline = (Get-Date).AddMinutes(4)
    while (-not (Test-Docker)) {
        if ((Get-Date) -gt $deadline) { throw 'Docker Desktop did not start. Open it and check what it says.' }
        Start-Sleep -Seconds 3
    }
}

# Docker publishes ports to the whole network by default, and the local database has a well-known
# password. Containers on this network are only reachable from this computer.
function New-LocalNetwork {
    if (docker network ls --filter "name=^$network$" --format '{{.Name}}') { return }
    docker network create -o com.docker.network.bridge.host_binding_ipv4=127.0.0.1 $network | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the Docker network.' }
}

# On each device, 127.0.0.1:54321 becomes this computer. Nothing is opened to the network.
function Connect-Devices {
    $adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
    if (-not (Test-Path $adb)) { Write-Host 'adb was not found, so no device was connected.'; return }
    $devices = @(& $adb devices | Select-String '^(\S+)\s+device$' | ForEach-Object { $_.Matches[0].Groups[1].Value })
    if ($devices.Count -eq 0) { Write-Host 'No phone or emulator found. Connect one, then run: scripts\skypass-server.ps1 connect'; return }
    foreach ($d in $devices) {
        & $adb -s $d reverse tcp:54321 tcp:54321 | Out-Null
        if ($LASTEXITCODE -eq 0) { Write-Host "Connected $d" } else { Write-Host "Could not connect $d" }
    }
}

# The only paths the app uses. The database, its admin page and the gateway's other routes stay on
# this computer; user administration is answered by a fixed text instead of the server.
$tailscale = "$env:ProgramFiles\Tailscale\tailscale.exe"
$publicPaths = [ordered]@{
    '/auth/v1/admin' = 'text:Not available'
    '/auth/v1' = 'http://127.0.0.1:54321/auth/v1'
    '/rest/v1' = 'http://127.0.0.1:54321/rest/v1'
    '/realtime/v1/websocket' = 'http://127.0.0.1:54321/realtime/v1/websocket'
}

function Open-Public {
    if (-not (Test-Path $tailscale)) { throw 'Tailscale is not installed.' }
    foreach ($path in $publicPaths.Keys) {
        & $tailscale funnel --bg --yes --set-path=$path $publicPaths[$path] | Out-Host
        if ($LASTEXITCODE -ne 0) { Close-Public; throw 'Could not open the server to the internet; see the message above.' }
    }
    $name = (& $tailscale status --json | ConvertFrom-Json).Self.DNSName.TrimEnd('.')
    Write-Host "Skypass is public at https://$name while this computer is on. Close it with: scripts\skypass-server.ps1 private"
}

function Close-Public {
    if (-not (Test-Path $tailscale)) { return }
    # Only this script's paths; anything else shared with Tailscale is left alone.
    $shared = (& $tailscale funnel status --json) -join "`n"
    foreach ($path in $publicPaths.Keys) {
        if ($shared -notmatch ('"' + [regex]::Escape($path) + '"')) { continue }
        & $tailscale funnel --yes --set-path=$path off | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "Could not close $path. Run: tailscale funnel reset" }
    }
    Write-Host 'Skypass is not open to the internet.'
}

Push-Location $root
try {
    # Every Supabase command reads the keys, so they have to exist first.
    node "$PSScriptRoot\skypass-secrets.mjs"
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the server keys.' }
    switch ($Action) {
        'start' {
            Start-Docker
            New-LocalNetwork
            npx --yes $cli start --network-id $network
            if ($LASTEXITCODE -ne 0) { throw 'Supabase did not start; see the message above.' }
            Connect-Devices
            Write-Host 'Skypass is running. Its data: http://127.0.0.1:54323'
        }
        'connect' { Connect-Devices }
        'stop' { Close-Public; npx --yes $cli stop }
        'public' { Open-Public }
        'private' { Close-Public }
        'status' { npx --yes $cli status }
    }
} finally {
    Pop-Location
}
