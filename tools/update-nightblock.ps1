<#
Nightblock updater. Double-click "Update Nightblock.bat" (next to this script), or run:
  powershell -ExecutionPolicy Bypass -File update-nightblock.ps1 [-Modrinth] [-Instance <folder>] [-Server <folder>]

It fetches the newest Nightblock .mrpack from GitHub (the repo's dist/ folder) and updates an EXISTING game folder in
place - no importing in the launcher:
  - every mod, texture pack and shader the pack lists is downloaded from Modrinth and checked against its sha512;
    files already there with the right hash are left alone;
  - the Nightblock jar and Nightblock's own packs come out of the .mrpack; older nightblock-*.jar files are removed,
    and so is anything a previous run of this updater installed that the new pack no longer lists;
  - a game folder gets its texture packs switched on in options.txt (only that line is touched), so the server's
    "use this resource pack?" prompt is not needed.
Default target: the CurseForge instance "Nightblock". -Modrinth: the Modrinth App profile "Nightblock" instead.
-Instance: any game folder. -Server: a server folder (server-side files only; nothing client-only goes there).
Close the game (or stop the server) first.
#>
param(
    [switch]$Modrinth,
    [string]$Instance = "",
    [string]$Server = "",
    [string]$Repo = "coreysdavis/nightblockmodjava"
)
$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
Add-Type -AssemblyName System.IO.Compression.FileSystem

function Say($t, $c = "Gray") { Write-Host $t -ForegroundColor $c }

# Launchers and virus scanners open a jar for a few seconds when the folder changes. Wait for that instead of failing.
$patience = 20
function Retry([scriptblock]$do, $name) {
    $until = (Get-Date).AddSeconds($patience); $told = $false
    while ($true) {
        try { & $do; return } catch {
            $x = $_.Exception
            while ($x.InnerException) { $x = $x.InnerException }
            if (-not ($x -is [IO.IOException] -or $x -is [UnauthorizedAccessException])) { throw }
            if ((Get-Date) -gt $until) {
                Say ""
                Say "Another program is still using $name, so the update is NOT finished." Red
                Say "Close Minecraft and the CurseForge / Modrinth app (or stop the server), then run this updater again." Red
                exit 1
            }
            if (-not $told) { Say "  wait    $name is in use, trying again for up to $patience seconds..." DarkYellow; $told = $true }
            Start-Sleep -Milliseconds 500
        }
    }
}

$isServer = $Server -ne ""
if ($isServer) { $dir = $Server }
elseif ($Instance -ne "") { $dir = $Instance }
elseif ($Modrinth) { $dir = Join-Path $env:APPDATA "ModrinthApp\profiles\Nightblock" }
else { $dir = Join-Path $env:USERPROFILE "curseforge\minecraft\Instances\Nightblock" }

# 1. What is on GitHub.
$api = "https://api.github.com/repos/$Repo/contents/dist"
$list = Invoke-RestMethod -Uri $api -Headers @{ "User-Agent" = "nightblock-updater" }

# First time: no Nightblock instance yet. Fetch the pack to import once in the launcher; after that, this updates it.
if (-not (Test-Path $dir)) {
    if ($isServer -or $Instance -ne "") { Say "Not found: $dir" Red; exit 1 }
    $want = if ($Modrinth) { "nightblock-pack-*.mrpack" } else { "nightblock-pack-*-curseforge.zip" }
    $first = $list | Where-Object { $_.name -like $want } | Select-Object -First 1
    $dl = Join-Path $env:USERPROFILE "Downloads"
    New-Item -ItemType Directory -Force -Path $dl | Out-Null
    $to = Join-Path $dl $first.name
    Say "No Nightblock instance yet ($dir). Downloading $($first.name) to your Downloads folder..." Cyan
    Invoke-WebRequest -Uri $first.download_url -OutFile $to -UseBasicParsing -Headers @{ "User-Agent" = "nightblock-updater" }
    Say ""
    if ($Modrinth) {
        Say "First-time install, once:" Green
        Say "  In the Modrinth App: + (Create instance) > From file > pick $to"
        Say "  Name it exactly: Nightblock"
    } else {
        Say "First-time install, once:" Green
        Say "  In CurseForge: Minecraft > Create Custom Profile > Import (top right) > pick $to"
        Say "  Keep the name Nightblock."
    }
    Say "After that, just run this updater whenever there is a new version." Green
    Start-Process explorer.exe "/select,`"$to`""
    exit 0
}
Say "Updating: $dir" Cyan

# Is it running? A game or server holding its files would make the copy fail half way.
$lock = Get-ChildItem -Path $dir -Recurse -Filter session.lock -ErrorAction SilentlyContinue | Where-Object {
    try { $s = [IO.File]::Open($_.FullName, 'Open', 'ReadWrite', 'None'); $s.Close(); $false } catch { $true } }
if ($lock) { Say "Something is still running in that folder (a world is open). Close the game / stop the server and try again." Red; exit 1 }

# The same for the mods themselves: a game at its title screen has no world open but does hold its jars. Checked before
# anything is changed, so a refusal here leaves the folder as it was.
Get-ChildItem -Path (Join-Path $dir "mods") -Filter *.jar -ErrorAction SilentlyContinue | ForEach-Object {
    $jarFile = $_.FullName
    Retry { ([IO.File]::Open($jarFile, 'Open', 'Read', 'None')).Close() } "mods/$($_.Name)" }

$entry = $list | Where-Object { $_.name -like "nightblock-pack-*.mrpack" } | Select-Object -First 1
if (-not $entry) { Say "No .mrpack in $api" Red; exit 1 }
$tmp = Join-Path $env:TEMP "nightblock-update"
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
$pack = Join-Path $tmp $entry.name
Say "Downloading $($entry.name)"
Invoke-WebRequest -Uri $entry.download_url -OutFile $pack -UseBasicParsing -Headers @{ "User-Agent" = "nightblock-updater" }

$zip = [IO.Compression.ZipFile]::OpenRead($pack)
try {
    $idxEntry = $zip.GetEntry("modrinth.index.json")
    $r = New-Object IO.StreamReader($idxEntry.Open())
    $index = $r.ReadToEnd() | ConvertFrom-Json
    $r.Close()
    Say "Pack: Nightblock $($index.versionId)" Cyan

    function Sha512($path) { (Get-FileHash -Algorithm SHA512 -Path $path).Hash.ToLower() }
    $installed = New-Object System.Collections.Generic.List[string]

    # 2. Mods and packs from Modrinth.
    foreach ($f in $index.files) {
        $side = if ($isServer) { $f.env.server } else { $f.env.client }
        if ($side -eq "unsupported") { continue }
        $to = Join-Path $dir ($f.path -replace '/', '\')
        $installed.Add($f.path)
        if ((Test-Path $to) -and (Sha512 $to) -eq $f.hashes.sha512.ToLower()) { Say "  ok      $($f.path)"; continue }
        New-Item -ItemType Directory -Force -Path (Split-Path $to) | Out-Null
        Say "  get     $($f.path)" Yellow
        Invoke-WebRequest -Uri $f.downloads[0] -OutFile "$to.part" -UseBasicParsing -Headers @{ "User-Agent" = "nightblock-updater" }
        if ((Sha512 "$to.part") -ne $f.hashes.sha512.ToLower()) { Remove-Item "$to.part"; throw "Checksum mismatch for $($f.path)" }
        Retry { Move-Item -Force "$to.part" $to } $f.path
    }

    # 3. Nightblock's own files from the pack. A server only takes the mods.
    foreach ($e in $zip.Entries) {
        if (-not $e.FullName.StartsWith("overrides/") -or $e.FullName.EndsWith("/")) { continue }
        $rel = $e.FullName.Substring("overrides/".Length)
        if ($rel -eq "options.txt") { continue }               # never overwrite the player's own settings
        if ($isServer -and -not $rel.StartsWith("mods/")) { continue }
        $to = Join-Path $dir ($rel -replace '/', '\')
        if ($rel.StartsWith("config/") -and (Test-Path $to)) { $installed.Add($rel); continue }   # keep the player's own setting
        New-Item -ItemType Directory -Force -Path (Split-Path $to) | Out-Null
        Retry { [IO.Compression.ZipFileExtensions]::ExtractToFile($e, $to, $true) } $rel
        $installed.Add($rel)
        Say "  put     $rel" Yellow
    }

    # 4. Out with the old: other Nightblock jars, and what the last update put in that this pack no longer has.
    $jar = ($installed | Where-Object { $_ -like "mods/nightblock-*.jar" } | Select-Object -First 1)
    Get-ChildItem (Join-Path $dir "mods") -Filter "nightblock-*.jar" | Where-Object { "mods/$($_.Name)" -ne $jar } | ForEach-Object {
        Say "  remove  mods/$($_.Name)" DarkYellow
        $gone = $_.FullName; Retry { Remove-Item $gone } "mods/$($_.Name)" }
    $record = Join-Path $dir ".nightblock-update.json"
    if (Test-Path $record) {
        foreach ($old in (Get-Content $record -Raw | ConvertFrom-Json)) {
            if ($installed -contains $old) { continue }
            $p = Join-Path $dir ($old -replace '/', '\')
            if (Test-Path $p) { Say "  remove  $old" DarkYellow; Retry { Remove-Item $p } $old }
        }
    }
    ConvertTo-Json @($installed) | Set-Content -Encoding UTF8 $record

    # 5. A game folder: switch the texture packs on (only the resourcePacks line), so no server prompt is needed.
    if (-not $isServer) {
        $want = $null
        $oe = $zip.GetEntry("overrides/options.txt")
        if ($oe) {
            $r = New-Object IO.StreamReader($oe.Open())
            $want = ($r.ReadToEnd() -split "`r?`n") | Where-Object { $_ -like "resourcePacks:*" } | Select-Object -First 1
            $r.Close()
        }
        if ($want) {
            $opt = Join-Path $dir "options.txt"
            if (Test-Path $opt) {
                $lines = Get-Content $opt
                if ($lines -match '^resourcePacks:') { $lines = $lines -replace '^resourcePacks:.*$', $want } else { $lines += $want }
                $lines | Set-Content -Encoding ASCII $opt
            } else { $want | Set-Content -Encoding ASCII $opt }
            Say "  options $want" Yellow
        }
    }
} finally { $zip.Dispose() }

Say ""
Say "Nightblock $($index.versionId) is installed in $dir" Green
if (-not $isServer) { Say "Start the game from the launcher as usual." Green }
