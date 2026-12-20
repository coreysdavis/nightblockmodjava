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

# ---- the window ----
$form = New-Object Windows.Forms.Form
$form.Text = "Nightblock sounds - $Instance"
$form.Size = New-Object Drawing.Size(900, 640)
$form.StartPosition = "CenterScreen"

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
$form.Add_FormClosing({ Save-Plan })

if ($InstallOnly) { Load-Library ((Resolve-Path $Library).Path.TrimEnd('\')); Install; exit 0 }
$last = Join-Path $env:APPDATA "nightblock-sounds-last.txt"
if (Test-Path $last) { $p = (Get-Content $last -Raw).Trim(); if (Test-Path $p) { Load-Library $p } }
if (-not $script:lib) { Say "Pick the folder with your music and sound files to start." }
$form.Add_FormClosed({ if ($script:lib) { Set-Content -Path $last -Value $script:lib } })
if (-not $ffmpeg) { Say "$($status.Text)  (ffmpeg not found: only .ogg files can be installed.)" }
[Windows.Forms.Application]::Run($form)
