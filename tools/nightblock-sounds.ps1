<#
Nightblock Sound Manager. Double-click "Nightblock-Sounds.bat" (next to this script).

Your own music and sound effects go into Nightblock's drop-in folders (<game folder>/nightblock/music and /sounds, see
the README). This window does the filing for you:
  1. Pick your library: any folder with your music and sound files (.ogg, .mp3, .wav, .flac, .m4a).
  2. Each file gets a slot from the drop-down: what it should play as (night music, the night bell, the Brute's groan...).
     Files named like a slot (night_bell02.ogg, hellhound_bite.wav) are matched for you. "(not used)" leaves it out,
     so the game keeps its own sound there.
  3. Install: copies them into the game, converting to Ogg (sounds in the world to mono) when ffmpeg is installed.
     Whatever this tool installed before is cleared from those folders first, and the same file twice in one slot is
     kept once, so re-installing after you update a song never leaves old copies behind. Files you put in the
     folders by hand are left alone.
  Listen (the second row): "Play my file" plays the file in the selected row. "Play the game's sound" plays what the
     slot in the box beside it sounds like now, before your file replaces it - the box follows the row you pick, or
     choose any slot there to browse. Press it again for the next variant (a zombie has several groans). "Stop" stops.
     Uses ffplay (comes with ffmpeg) when it is installed, otherwise Windows Media Player.
Your choices are saved in the library folder (nightblock-sounds.json), so next time it opens as you left it.
  Export: the library plus your choices as one .nbsounds file. On the laptop: Import that file - it unpacks into
  Documents\Nightblock Sounds and installs it there in one go.
Restart Minecraft (or press F3+T in game) to hear changes.
#>
param(
    [string]$Instance = (Join-Path $env:USERPROFILE "curseforge\minecraft\Instances\Nightblock"),
    [string]$Library = "",      # with -InstallOnly: no window, install this library as its saved choices say
    [switch]$InstallOnly
)
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Windows.Forms, System.Drawing, System.IO.Compression.FileSystem

$NOT = "(not used)"
$AUDIO = @(".ogg", ".mp3", ".wav", ".flac", ".m4a", ".aac", ".opus")
$root = Join-Path $Instance "nightblock"
$ffmpeg = (Get-Command ffmpeg -ErrorAction SilentlyContinue).Source
$ffplay = (Get-Command ffplay -ErrorAction SilentlyContinue).Source

function Fail($m) { if ($InstallOnly) { Write-Host $m -ForegroundColor Red } else { [Windows.Forms.MessageBox]::Show($m, "Nightblock sounds") | Out-Null } }
if (-not (Test-Path (Join-Path $root "music"))) {
    Fail "Nightblock's sound folders were not found in:`n$Instance`n`nStart Nightblock once (it makes them), or run this with -Instance <your game folder>."
    exit 1
}

# Every slot: the music folders, and each sound folder that has no folders inside it.
function Get-Slots {
    $s = New-Object System.Collections.Generic.List[string]
    Get-ChildItem (Join-Path $root "music") -Directory | ForEach-Object { $s.Add("music/" + $_.Name) }
    Get-ChildItem (Join-Path $root "sounds") -Directory -Recurse | Where-Object { -not (Get-ChildItem $_.FullName -Directory) } |
        ForEach-Object { $s.Add("sounds/" + $_.FullName.Substring((Join-Path $root "sounds").Length + 1).Replace('\', '/')) }
    $s.Sort()
    return @($NOT) + $s
}
$slots = Get-Slots

function Guess($file) {
    $b = [IO.Path]::GetFileNameWithoutExtension($file).ToLower() -replace '[\s\-]+', '_' -replace '_?\d+$', ''
    foreach ($s in $slots) { if ($s -ne $NOT -and ($s -replace '^(music|sounds)/', '' -replace '/', '_') -eq $b) { return $s } }
    return $NOT
}

# ---- the game's own sounds, to hear what a slot replaces ----
# Which sound each slot stands in for: the game writes it into sounds/NAMING.md (creatures' "Sounds like now" column).
$replaces = @{ "music/day" = "nightblock:music_day"; "music/night" = "nightblock:music_night"
               "music/boss" = "nightblock:music_night"; "music/menu" = "minecraft:music.menu" }
$whatIs = @{ "music/day" = "Day music"; "music/night" = "Night music"; "music/boss" = "Boss music (the night music, until you add your own)"
             "music/menu" = "Title screen music" }
$naming = Join-Path $root "sounds\NAMING.md"
if (Test-Path $naming) {
    $sec = ""; $who = ""
    foreach ($ln in Get-Content $naming) {
        if ($ln -match '^#+ (.+?) - `sounds/([^/`]+)/`') { $who = $matches[1]; $sec = $matches[2] + "/"; continue }
        if ($ln -match '^## ') { $sec = ""; $who = ""; continue }
        if ($ln -match '^\| `([^`]+)/` \|([^|]*)\|?(.*)$') {
            $slot = "sounds/" + $sec + $matches[1]; $what = $matches[2].Trim(); $rest = $matches[3]
            $id = if ($rest -match '`([a-z0-9_.\-]+:[a-z0-9_./\-]+)`') { $matches[1] } elseif (-not $sec) { "nightblock:" + $matches[1] } else { $null }
            if ($id) { $replaces[$slot] = $id; $whatIs[$slot] = (@($who, $what) | Where-Object { $_ }) -join ": " }
        }
    }
}
function Sound-Id($slot) {
    if ($replaces.ContainsKey($slot)) { return $replaces[$slot] }
    if ($slot -match '^sounds/([^/]+)/([^/]+)$') { return $matches[1] + ":" + $matches[2] }   # sounds/minecraft/block.chest.open
    if ($slot -match '^sounds/([^/]+)$') { return "nightblock:" + $matches[1] }
    return $null
}

# Minecraft's sounds: the launcher's assets folder (CurseForge's, else the official launcher's) and the index for this version.
$script:mcIndex = $null; $script:mcObjects = $null; $script:mcEvents = $null
function Find-Assets {
    if ($script:mcIndex) { return $true }
    $ver = "1.20.1"
    $inst = Join-Path $Instance "minecraftinstance.json"
    if (Test-Path $inst) { try { $v = (Get-Content $inst -Raw | ConvertFrom-Json).gameVersion; if ($v) { $ver = $v } } catch {} }
    $cands = @((Join-Path $Instance "..\..\Install"), (Join-Path $env:APPDATA ".minecraft"))
    foreach ($c in $cands) {
        $assets = Join-Path $c "assets"
        if (-not (Test-Path (Join-Path $assets "indexes"))) { continue }
        $id = $null
        $vj = Join-Path $c "versions\$ver\$ver.json"
        if (Test-Path $vj) { try { $id = (Get-Content $vj -Raw | ConvertFrom-Json).assetIndex.id } catch {} }
        $ij = if ($id) { Join-Path $assets "indexes\$id.json" } else { $null }
        if (-not $ij -or -not (Test-Path $ij)) {   # no version file: the index that holds the most objects is a fair guess
            $ij = (Get-ChildItem (Join-Path $assets "indexes") -Filter *.json | Sort-Object Length -Descending | Select-Object -First 1).FullName
        }
        if (-not $ij) { continue }
        $script:mcIndex = (Get-Content $ij -Raw | ConvertFrom-Json).objects
        $script:mcObjects = Join-Path $assets "objects"
        $sj = $script:mcIndex.'minecraft/sounds.json'
        if ($sj) { $script:mcEvents = Get-Content (Join-Path $script:mcObjects ($sj.hash.Substring(0, 2) + "\" + $sj.hash)) -Raw | ConvertFrom-Json }
        return $true
    }
    return $false
}

# Nightblock's own sounds: in its jar in the mods folder.
$script:nbJar = $null; $script:nbEvents = $null
function Find-Jar {
    if ($script:nbEvents) { return $true }
    $script:nbJar = (Get-ChildItem (Join-Path $Instance "mods") -Filter "nightblock-*.jar" -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending | Select-Object -First 1).FullName
    if (-not $script:nbJar) { return $false }
    $z = [IO.Compression.ZipFile]::OpenRead($script:nbJar)
    try {
        $e = $z.GetEntry("assets/nightblock/sounds.json")
        $r = New-Object IO.StreamReader($e.Open()); $script:nbEvents = $r.ReadToEnd() | ConvertFrom-Json; $r.Dispose()
    } finally { $z.Dispose() }
    return $true
}

$preview = Join-Path $env:TEMP "nightblock-sounds-preview"
New-Item -ItemType Directory -Force -Path $preview | Out-Null
Get-ChildItem $preview -File -ErrorAction SilentlyContinue | Remove-Item -ErrorAction SilentlyContinue

# Every file a sound id can play (an id can point at other ids), as "namespace:path" without .ogg.
function Sound-Files($id, $depth = 0) {
    $ns, $name = $id.Split(":", 2)
    $events = if ($ns -eq "minecraft") { if (Find-Assets) { $script:mcEvents } } elseif ($ns -eq "nightblock") { if (Find-Jar) { $script:nbEvents } }
    if (-not $events -or $depth -gt 4) { return @() }
    $ev = $events.$name
    if (-not $ev) { return @() }
    $out = @()
    foreach ($s in $ev.sounds) {
        $n = if ($s -is [string]) { $s } else { $s.name }
        $isEvent = ($s -isnot [string]) -and $s.type -eq "event"
        if ($n -notmatch ':') { $n = "${ns}:$n" }
        if ($isEvent) { $out += Sound-Files $n ($depth + 1) } else { $out += $n }
    }
    return $out
}

# One sound file, copied out where a player can open it.
function Sound-Path($f) {
    $ns, $name = $f.Split(":", 2)
    $dest = Join-Path $preview (($f -replace '[:/]', '_') + ".ogg")
    if (Test-Path $dest) { return $dest }
    if ($ns -eq "minecraft") {
        $o = $script:mcIndex."minecraft/sounds/$name.ogg"
        if (-not $o) { return $null }
        Copy-Item (Join-Path $script:mcObjects ($o.hash.Substring(0, 2) + "\" + $o.hash)) $dest
    } else {
        $z = [IO.Compression.ZipFile]::OpenRead($script:nbJar)
        try {
            $e = $z.GetEntry("assets/$ns/sounds/$name.ogg")
            if (-not $e) { return $null }
            [IO.Compression.ZipFileExtensions]::ExtractToFile($e, $dest, $true)
        } finally { $z.Dispose() }
    }
    return $dest
}

$script:player = $null; $script:wmp = $null
function Stop-Sound {
    if ($script:player -and -not $script:player.HasExited) { try { $script:player.Kill() } catch {} }
    $script:player = $null
    if ($script:wmp) { try { $script:wmp.controls.stop() } catch {} }
}
function Play-Sound($path) {
    Stop-Sound
    if ($ffplay) {
        $script:player = Start-Process $ffplay -ArgumentList @("-nodisp", "-autoexit", "-loglevel", "quiet", "`"$path`"") -WindowStyle Hidden -PassThru
    } else {
        if (-not $script:wmp) { $script:wmp = New-Object -ComObject WMPlayer.OCX; $script:wmp.settings.autoStart = $true }
        $script:wmp.URL = $path
    }
}

$script:turn = @{}   # which variant of each slot's sound plays next
function Play-Default($slot) {
    if (-not $slot -or $slot -eq $NOT) { Say "Pick a slot in the box first."; return }
    $id = Sound-Id $slot
    if (-not $id) { Say "Not sure which game sound $slot replaces."; return }
    $files = @(Sound-Files $id)
    if (-not $files.Count) {
        $where = if ($id.StartsWith("minecraft:")) {
                     if (Find-Assets) { "the game has no sound there (it is silent), or that is not a sound name" } else { "Minecraft's sound files were not found (start the game once from this computer)" } }
                 elseif ($id.StartsWith("nightblock:")) {
                     if (Find-Jar) { "Nightblock has no sound there" } else { "Nightblock's jar was not found in the mods folder" } }
                 else { "only Minecraft's and Nightblock's own sounds can be played here" }
        Say "Can't play $id - $where."; return
    }
    $i = if ($script:turn.ContainsKey($slot)) { ($script:turn[$slot] + 1) % $files.Count } else { 0 }
    $script:turn[$slot] = $i
    $p = Sound-Path $files[$i]
    if (-not $p) { Say "Can't find the file for $($files[$i])."; return }
    Play-Sound $p
    $of = if ($files.Count -gt 1) { "  (variant $($i + 1) of $($files.Count): press again for the next)" } else { "" }
    Say "Playing the game's sound for $slot = $id$of"
}

function Play-Mine {
    $r = $grid.CurrentRow
    if (-not $r -or -not $script:lib) { Say "Pick a file in the list first."; return }
    Play-Sound (Join-Path $script:lib $r.Cells[0].Value)
    Say "Playing $($r.Cells[0].Value)"
}

# ---- the window ----
$form = New-Object Windows.Forms.Form
$form.Text = "Nightblock sounds - $Instance"
$form.Size = New-Object Drawing.Size(1020, 660)
$form.StartPosition = "CenterScreen"

# Second row (made first, so it docks under the first): listen to a file, and to what its slot sounds like now.
$hear = New-Object Windows.Forms.FlowLayoutPanel
$hear.Dock = "Top"; $hear.Height = 36; $hear.Padding = New-Object Windows.Forms.Padding(6, 2, 6, 2); $hear.WrapContents = $false
$form.Controls.Add($hear)
function HBtn($t, $f) { $b = New-Object Windows.Forms.Button; $b.Text = $t; $b.AutoSize = $true; $b.Add_Click($f); $hear.Controls.Add($b); $b }
HBtn ([char]0x25B6 + " Play my file") { Play-Mine } | Out-Null
$sep = New-Object Windows.Forms.Label; $sep.Text = "   The game's sound for:"; $sep.AutoSize = $true; $sep.Margin = New-Object Windows.Forms.Padding(3, 8, 0, 0)
$hear.Controls.Add($sep)
$pick = New-Object Windows.Forms.ComboBox
$pick.DropDownStyle = "DropDownList"; $pick.Width = 260; $pick.MaxDropDownItems = 30; $pick.Margin = New-Object Windows.Forms.Padding(3, 5, 3, 0)
$pick.Items.AddRange([object[]]@($slots | Where-Object { $_ -ne $NOT }))
$hear.Controls.Add($pick)
HBtn ([char]0x25B6 + " Play the game's sound") { Play-Default $pick.SelectedItem } | Out-Null
HBtn ([char]0x25A0 + " Stop") { Stop-Sound; Say "Stopped." } | Out-Null
$what = New-Object Windows.Forms.Label; $what.AutoSize = $true; $what.Margin = New-Object Windows.Forms.Padding(6, 8, 0, 0); $what.ForeColor = [Drawing.Color]::DimGray
$hear.Controls.Add($what)
$pick.Add_SelectedIndexChanged({
    $s = $pick.SelectedItem
    $id = Sound-Id $s
    $what.Text = if ($whatIs.ContainsKey($s)) { $whatIs[$s] + "  (" + $id + ")" } elseif ($id) { $id } else { "" }
})

$top = New-Object Windows.Forms.FlowLayoutPanel
$top.Dock = "Top"; $top.Height = 40; $top.Padding = New-Object Windows.Forms.Padding(6)
$form.Controls.Add($top)
function Btn($t, $f) { $b = New-Object Windows.Forms.Button; $b.Text = $t; $b.AutoSize = $true; $b.Add_Click($f); $top.Controls.Add($b); $b }

$grid = New-Object Windows.Forms.DataGridView
$grid.Dock = "Fill"; $grid.AllowUserToAddRows = $false; $grid.RowHeadersVisible = $false
$grid.AutoSizeColumnsMode = "Fill"; $grid.SelectionMode = "FullRowSelect"
$cFile = New-Object Windows.Forms.DataGridViewTextBoxColumn; $cFile.HeaderText = "File"; $cFile.ReadOnly = $true; $cFile.FillWeight = 45
$cSlot = New-Object Windows.Forms.DataGridViewComboBoxColumn; $cSlot.HeaderText = "Plays as"; $cSlot.FillWeight = 40
$cSlot.Items.AddRange([object[]]$slots); $cSlot.FlatStyle = "Flat"
$cNote = New-Object Windows.Forms.DataGridViewTextBoxColumn; $cNote.HeaderText = "Note"; $cNote.ReadOnly = $true; $cNote.FillWeight = 15
$grid.Columns.AddRange($cFile, $cSlot, $cNote)
$grid.Add_CurrentCellDirtyStateChanged({ if ($grid.IsCurrentCellDirty) { $grid.CommitEdit("CurrentCellChange") | Out-Null } })
$form.Controls.Add($grid)
$grid.BringToFront()
# The slot box follows the row you are on (and its slot when you change it); double-click a file name to hear it.
function Follow-Row {
    $r = $grid.CurrentRow
    if ($r -and $r.Cells[1].Value -and $r.Cells[1].Value -ne $NOT -and $pick.Items.Contains($r.Cells[1].Value)) { $pick.SelectedItem = $r.Cells[1].Value }
}
$grid.Add_CurrentCellChanged({ Follow-Row })
$grid.Add_CellValueChanged({ Follow-Row })
$grid.Add_CellDoubleClick({ param($s, $e) if ($e.RowIndex -ge 0 -and $e.ColumnIndex -eq 0) { Play-Mine } })

$status = New-Object Windows.Forms.Label
$status.Dock = "Bottom"; $status.Height = 24; $status.Padding = New-Object Windows.Forms.Padding(6, 4, 0, 0)
$form.Controls.Add($status)
function Say($t) { if ($InstallOnly) { Write-Host $t } else { $status.Text = $t; $form.Refresh() } }

$script:lib = $null
function Plan-Path { Join-Path $script:lib "nightblock-sounds.json" }

function Load-Library($dir) {
    $script:lib = $dir
    $saved = @{}
    if (Test-Path (Plan-Path)) { (Get-Content (Plan-Path) -Raw | ConvertFrom-Json).PSObject.Properties | ForEach-Object { $saved[$_.Name] = $_.Value } }
    $grid.Rows.Clear()
    Get-ChildItem $dir -File -Recurse | Where-Object { $AUDIO -contains $_.Extension.ToLower() } | Sort-Object FullName | ForEach-Object {
        $rel = $_.FullName.Substring($dir.Length).TrimStart('\')
        $slot = if ($saved.ContainsKey($rel)) { $saved[$rel] } else { Guess $_.Name }
        if ($slots -notcontains $slot) { $slot = $NOT }
        $note = if ($_.Extension.ToLower() -ne ".ogg") { if ($ffmpeg) { "converted" } else { "needs ffmpeg" } } else { "" }
        $grid.Rows.Add($rel, $slot, $note) | Out-Null
    }
    $used = @($grid.Rows | Where-Object { $_.Cells[1].Value -ne $NOT }).Count
    Say "$($grid.Rows.Count) files in $dir  -  $used given a slot (the matching names are filled in for you)."
}

function Save-Plan {
    if (-not $script:lib) { return }
    $o = [ordered]@{}
    foreach ($r in $grid.Rows) { $o[$r.Cells[0].Value] = $r.Cells[1].Value }
    $o | ConvertTo-Json | Set-Content -Encoding UTF8 (Plan-Path)
}

function Install {
    if (-not $script:lib) { Fail "Pick your library folder first."; return }
    Save-Plan
    $record = Join-Path $root ".sound-manager.json"
    $old = if (Test-Path $record) { @(Get-Content $record -Raw | ConvertFrom-Json) } else { @() }
    foreach ($f in $old) { $p = Join-Path $root $f; if (Test-Path $p) { Remove-Item $p } }
    $installed = New-Object System.Collections.Generic.List[string]
    $seen = @{}; $n = 0; $skipped = 0
    foreach ($r in $grid.Rows) {
        $slot = $r.Cells[1].Value
        if ($slot -eq $NOT) { continue }
        $src = Join-Path $script:lib $r.Cells[0].Value
        $hash = (Get-FileHash $src -Algorithm SHA1).Hash
        if ($seen.ContainsKey("$slot|$hash")) { continue }          # the same file twice in one slot
        $seen["$slot|$hash"] = $true
        $name = "nbsm_" + ([IO.Path]::GetFileNameWithoutExtension($src) -replace '[^A-Za-z0-9_\-]', '_') + ".ogg"
        $dest = Join-Path (Join-Path $root ($slot -replace '/', '\')) $name
        $mono = $slot.StartsWith("sounds/")
        Say "Installing $($r.Cells[0].Value) -> $slot"
        if ($ffmpeg -and ($mono -or [IO.Path]::GetExtension($src).ToLower() -ne ".ogg")) {
            $a = @("-v", "error", "-y", "-i", $src, "-vn", "-c:a", "libvorbis", "-q:a", "5")
            if ($mono) { $a += @("-ac", "1") }
            & $ffmpeg @($a + $dest)
            if ($LASTEXITCODE -ne 0) { $skipped++; continue }
        } elseif ([IO.Path]::GetExtension($src).ToLower() -eq ".ogg") {
            Copy-Item $src $dest -Force
        } else { $skipped++; continue }
        $installed.Add(($slot -replace '/', '\') + "\" + $name); $n++
    }
    ConvertTo-Json @($installed) | Set-Content -Encoding UTF8 $record
    $msg = "Installed $n files."
    if ($skipped) { $msg += " $skipped skipped (not Ogg and ffmpeg missing, or could not convert)." }
    Say "$msg Restart Minecraft or press F3+T to hear them."
}

function Export {
    if (-not $script:lib) { Fail "Pick your library folder first."; return }
    Save-Plan
    $d = New-Object Windows.Forms.SaveFileDialog
    $d.Filter = "Nightblock sounds (*.nbsounds)|*.nbsounds"; $d.FileName = "My Nightblock sounds.nbsounds"
    if ($d.ShowDialog() -ne "OK") { return }
    if (Test-Path $d.FileName) { Remove-Item $d.FileName }
    Say "Packing..."
    $z = [IO.Compression.ZipFile]::Open($d.FileName, "Create")
    try {
        foreach ($r in $grid.Rows) {
            if ($r.Cells[1].Value -eq $NOT) { continue }                 # only what is used travels
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, (Join-Path $script:lib $r.Cells[0].Value), $r.Cells[0].Value.Replace('\', '/')) | Out-Null
        }
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, (Plan-Path), "nightblock-sounds.json") | Out-Null
    } finally { $z.Dispose() }
    Say "Saved $($d.FileName). Copy it to the other computer and Import it there."
}

function Import {
    $d = New-Object Windows.Forms.OpenFileDialog
    $d.Filter = "Nightblock sounds (*.nbsounds)|*.nbsounds"
    if ($d.ShowDialog() -ne "OK") { return }
    $to = Join-Path ([Environment]::GetFolderPath("MyDocuments")) "Nightblock Sounds"
    New-Item -ItemType Directory -Force -Path $to | Out-Null
    $z = [IO.Compression.ZipFile]::OpenRead($d.FileName)
    try {
        foreach ($e in $z.Entries) {
            if ($e.FullName.EndsWith("/")) { continue }
            $p = Join-Path $to ($e.FullName -replace '/', '\')
            if (-not ([IO.Path]::GetFullPath($p)).StartsWith($to)) { continue }
            New-Item -ItemType Directory -Force -Path (Split-Path $p) | Out-Null
            [IO.Compression.ZipFileExtensions]::ExtractToFile($e, $p, $true)
        }
    } finally { $z.Dispose() }
    Load-Library $to
    Install
}

Btn "Pick library folder..." {
    $d = New-Object Windows.Forms.FolderBrowserDialog
    $d.Description = "The folder with your music and sound files"
    if ($d.ShowDialog() -eq "OK") { Load-Library $d.SelectedPath }
} | Out-Null
Btn "Install into the game" { Install } | Out-Null
Btn "Export .nbsounds..." { Export } | Out-Null
Btn "Import .nbsounds..." { Import } | Out-Null
Btn "Open game sound folders" { Start-Process explorer.exe $root } | Out-Null
$form.Add_FormClosing({ Save-Plan; Stop-Sound })

if ($InstallOnly) { Load-Library ((Resolve-Path $Library).Path.TrimEnd('\')); Install; exit 0 }
$last = Join-Path $env:APPDATA "nightblock-sounds-last.txt"
if (Test-Path $last) { $p = (Get-Content $last -Raw).Trim(); if (Test-Path $p) { Load-Library $p } }
if (-not $script:lib) { Say "Pick the folder with your music and sound files to start." }
$form.Add_FormClosed({ if ($script:lib) { Set-Content -Path $last -Value $script:lib } })
if (-not $ffmpeg) { Say "$($status.Text)  (ffmpeg not found: only .ogg files can be installed.)" }
[Windows.Forms.Application]::Run($form)
