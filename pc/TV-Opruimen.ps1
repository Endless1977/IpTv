# TV-Opruimen — Endless
# Zet overbodige vooraf geïnstalleerde apps op je Android-tv UIT (omkeerbaar) en maakt animaties sneller.
# Niets wordt echt gewist: met 'H' (herstellen) staat alles weer zoals het was.

$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$Host.UI.RawUI.WindowTitle = 'TV-Opruimen'

function Say($t, $c = 'White') { Write-Host $t -ForegroundColor $c }
function Stop-Here($t) { Say "`n$t" Red; Read-Host "`nDruk op Enter om te sluiten"; exit 1 }

Say "==============================================" Cyan
Say "  TV-Opruimen  —  je Android-tv sneller maken" Cyan
Say "==============================================`n" Cyan

# ---------- 1. ADB (Google platform-tools) ----------
$adb = Join-Path $here 'platform-tools\adb.exe'
if (-not (Test-Path $adb)) {
    Say "ADB-hulpprogramma van Google ophalen (eenmalig, ~7 MB)..." Yellow
    $zip = Join-Path $env:TEMP 'platform-tools.zip'
    try {
        Invoke-WebRequest -UseBasicParsing 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile $zip
        Expand-Archive -Path $zip -DestinationPath $here -Force
        Remove-Item $zip -ErrorAction SilentlyContinue
    } catch { Stop-Here "Downloaden mislukt: $($_.Exception.Message)`nControleer je internetverbinding en probeer opnieuw." }
}
if (-not (Test-Path $adb)) { Stop-Here "adb.exe niet gevonden na het downloaden." }
& $adb start-server 2>$null | Out-Null

# ---------- 2. Verbinden met de tv ----------
Say "Op de tv moet 'Netwerk-foutopsporing' aan staan (zie LEESMIJ.txt).`n" Gray
$last = ''
$lastFile = Join-Path $here 'laatste-tv.txt'
if (Test-Path $lastFile) { $last = (Get-Content $lastFile -Raw).Trim() }
# Zoekt op het thuisnetwerk naar apparaten met netwerk-foutopsporing aan (poort 5555)
function Find-Tvs {
    $nets = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { $_.IPAddress -notmatch '^(127\.|169\.254\.)' -and $_.PrefixOrigin -ne 'WellKnown' }
    $found = @()
    foreach ($n in $nets) {
        $base = ($n.IPAddress -split '\.')[0..2] -join '.'
        Say "Zoeken in $base.1 - $base.254 ..." Yellow
        $tasks = @{}
        foreach ($i in 1..254) {
            $addr = "$base.$i"
            if ($addr -eq $n.IPAddress) { continue }
            $c = New-Object System.Net.Sockets.TcpClient
            $tasks[$addr] = @($c, $c.ConnectAsync($addr, 5555))
        }
        Start-Sleep -Milliseconds 2500
        foreach ($k in $tasks.Keys) {
            $c, $t = $tasks[$k]
            if ($t.Status -eq 'RanToCompletion' -and $c.Connected) { $found += $k }
            try { $c.Close() } catch {}
        }
    }
    return $found | Sort-Object -Unique
}

$ip = Read-Host ("IP-adres van de tv" + $(if ($last) { " [Enter = $last, of typ 'zoek']" } else { " (Enter = automatisch zoeken)" }))
if (-not $ip -and $last) { $ip = $last }
if (-not $ip -or $ip -eq 'zoek') {
    $tvs = @(Find-Tvs)
    if ($tvs.Count -eq 0) {
        Stop-Here ("Geen tv gevonden met netwerk-foutopsporing aan.`n" +
            "Staat 'Netwerk-foutopsporing' / 'ADB via netwerk' aan in de ontwikkelaarsopties? Staan pc en tv op hetzelfde netwerk?`n" +
            "Je kunt ook het lange IPv6-adres van de tv invullen (bijv. fd4c:4b32:...).")
    }
    if ($tvs.Count -eq 1) { $ip = $tvs[0]; Say "Gevonden: $ip" Green }
    else {
        Say "Meerdere apparaten gevonden:" Yellow
        for ($i = 0; $i -lt $tvs.Count; $i++) { Say ("  {0}. {1}" -f ($i + 1), $tvs[$i]) }
        $pick = Read-Host "Welk nummer is de tv?"
        $ip = $tvs[[int]$pick - 1]
    }
}
$ip = $ip.Trim()
if ($ip -match '^\[.+\]:\d+$' -or $ip -match '^[\d.]+:\d+$') { $serial = $ip }          # met poort
elseif ($ip -match ':.*:') { $serial = "[$($ip.Trim('[',']'))]:5555" }                    # IPv6-adres
else { $serial = "${ip}:5555" }

function Get-State($s) {
    $lines = & $adb devices 2>$null
    foreach ($l in $lines) { if ($l -match ('^' + [regex]::Escape($s) + '\s+(\S+)')) { return $Matches[1] } }
    return ''
}

Say "`nVerbinden met $serial ..." Yellow
& $adb connect $serial 2>&1 | Out-Host
$state = Get-State $serial

if ($state -ne 'device') {
    if ($state -eq 'unauthorized' -or $state -eq '') {
        Say "`n>>> Kijk op de tv: er verschijnt een vraag 'USB-foutopsporing toestaan?'." Magenta
        Say ">>> Vink 'Altijd toestaan vanaf deze computer' aan en kies 'Toestaan'." Magenta
        for ($i = 0; $i -lt 30 -and $state -ne 'device'; $i++) {
            Start-Sleep -Seconds 2
            if ($state -eq '') { & $adb connect $serial 2>&1 | Out-Null }
            $state = Get-State $serial
        }
    }
}

if ($state -ne 'device') {
    Say "`nGewone verbinding lukt niet. Nieuwere Google TV's gebruiken 'Draadloze foutopsporing' met een koppelcode." Yellow
    Say "Op de tv: Ontwikkelaarsopties > Draadloze foutopsporing > 'Apparaat koppelen met koppelingscode'." Gray
    $pairAddr = Read-Host "Koppel-adres zoals op de tv (bijv. 192.168.1.50:37123) — of Enter om te stoppen"
    if (-not $pairAddr) { Stop-Here "Verbinding mislukt. Zie LEESMIJ.txt bij 'Problemen'." }
    $code = Read-Host "Koppelcode (6 cijfers)"
    & $adb pair $pairAddr $code 2>&1 | Out-Host
    $serial = Read-Host "IP-adres en poort onder 'Draadloze foutopsporing' (bijv. 192.168.1.50:41234)"
    & $adb connect $serial 2>&1 | Out-Host
    Start-Sleep -Seconds 2
    $state = Get-State $serial
    if ($state -ne 'device') { Stop-Here "Verbinding mislukt (status: '$state'). Zie LEESMIJ.txt bij 'Problemen'." }
}
Set-Content -Path $lastFile -Value ($serial -replace ':5555$', '')
Say "Verbonden!`n" Green

function Sh([string]$cmd) { & $adb -s $serial shell $cmd 2>&1 }
function Free-MB { $m = (Sh 'cat /proc/meminfo') -join "`n"; if ($m -match 'MemAvailable:\s+(\d+)') { [math]::Round([int64]$Matches[1] / 1024) } else { 0 } }

$model = ((Sh 'getprop ro.product.manufacturer') + ' ' + (Sh 'getprop ro.product.model')).Trim()
Say "Tv: $model" Cyan

# ---------- Lijst ----------
# Gekozen samen met Endless (29-11-2026): Netflix, Disney+ en Prime Video blijven.
$apps = @(
    [pscustomobject]@{ Pkg = 'com.google.android.youtube.tv';            Name = 'YouTube';                        On = $true }
    [pscustomobject]@{ Pkg = 'com.google.android.youtube.tvmusic';       Name = 'YouTube Music';                  On = $true }
    [pscustomobject]@{ Pkg = 'com.google.android.videos';                Name = 'Google Play Films';              On = $true }
    [pscustomobject]@{ Pkg = 'com.google.android.play.games';            Name = 'Google Play Games';              On = $true }
    [pscustomobject]@{ Pkg = 'fusion.android.tv.demo';                   Name = 'RetailDemo (winkeldemo)';        On = $true }
    [pscustomobject]@{ Pkg = 'com.google.android.syncadapters.calendar'; Name = 'Google Agenda synchroniseren';   On = $true }
)
$keep = 'Netflix, Disney+, Prime Video'
$anim = $true

$installed = (Sh 'pm list packages') -replace '^package:', ''
$disabled  = (Sh 'pm list packages -d') -replace '^package:', ''
$apps = @($apps | Where-Object { $installed -contains $_.Pkg -or $disabled -contains $_.Pkg })

function Show-Menu {
    Clear-Host
    Say "TV-Opruimen — $model`n" Cyan
    Say "Deze apps worden UITGEZET (omkeerbaar). Typ een nummer om aan/uit te vinken:`n" White
    for ($i = 0; $i -lt $apps.Count; $i++) {
        $a = $apps[$i]
        $st = if ($disabled -contains $a.Pkg) { '  (staat al uit)' } else { '' }
        $box = if ($a.On) { '[x]' } else { '[ ]' }
        Say ("  {0}. {1} {2}{3}" -f ($i + 1), $box, $a.Name, $st) $(if ($a.On) { 'Green' } else { 'Gray' })
    }
    Say ("`n  A. {0} Animaties op 0,5x (menu's voelen sneller)" -f $(if ($anim) { '[x]' } else { '[ ]' })) $(if ($anim) { 'Green' } else { 'Gray' })
    Say "`n  Blijven gewoon staan: $keep, en alle tv- en systeemonderdelen." DarkGray
    Say "`n  Enter = uitvoeren    H = alles herstellen    Q = stoppen" Yellow
}

$logFile = Join-Path $here 'opruimen-log.txt'
function Log($t) { Add-Content -Path $logFile -Value ("{0}  {1}  {2}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm'), $serial, $t) -Encoding utf8 }

function Restore-All {
    Say "`nAlles herstellen..." Yellow
    foreach ($a in $apps) {
        Sh "cmd package install-existing $($a.Pkg)" | Out-Null
        $r = Sh "pm enable $($a.Pkg)"
        Say ("  {0}: {1}" -f $a.Name, ($r -join ' ')) Gray
        Log "herstel $($a.Pkg)"
    }
    foreach ($k in 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale') { Sh "settings put global $k 1.0" | Out-Null }
    Say "Klaar: alle apps staan weer aan en animaties op normaal." Green
}

while ($true) {
    Show-Menu
    $k = (Read-Host "`nKeuze").Trim().ToUpper()
    if ($k -eq 'Q') { exit 0 }
    if ($k -eq 'H') { Restore-All; Read-Host "`nDruk op Enter om te sluiten"; exit 0 }
    if ($k -eq 'A') { $anim = -not $anim; continue }
    if ($k -match '^\d+$' -and [int]$k -ge 1 -and [int]$k -le $apps.Count) { $apps[[int]$k - 1].On = -not $apps[[int]$k - 1].On; continue }
    if ($k -eq '') { break }
}

# ---------- Uitvoeren ----------
$before = Free-MB
Say "`nVrij werkgeheugen vooraf: $before MB`n" Cyan
foreach ($a in $apps | Where-Object { $_.On }) {
    Sh "am force-stop $($a.Pkg)" | Out-Null
    $r = (Sh "pm disable-user --user 0 $($a.Pkg)") -join ' '
    if ($r -match 'disabled') {
        Say ("  ✓ {0} uitgezet" -f $a.Name) Green; Log "uit $($a.Pkg) (disable-user)"
    } else {
        # sommige tv's weigeren uitzetten: dan voor deze gebruiker verwijderen (ook omkeerbaar)
        $r2 = (Sh "pm uninstall -k --user 0 $($a.Pkg)") -join ' '
        if ($r2 -match 'Success') { Say ("  ✓ {0} verwijderd voor deze gebruiker" -f $a.Name) Green; Log "uit $($a.Pkg) (uninstall --user 0)" }
        else { Say ("  ✗ {0}: {1} / {2}" -f $a.Name, $r, $r2) Red; Log "MISLUKT $($a.Pkg): $r / $r2" }
    }
}
if ($anim) {
    foreach ($k in 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale') { Sh "settings put global $k 0.5" | Out-Null }
    Say "  ✓ Animaties op 0,5x" Green; Log 'animaties 0.5'
}
Start-Sleep -Seconds 3
$after = Free-MB
Say ("`nVrij werkgeheugen nu: {0} MB ({1:+#;-#;0} MB)" -f $after, ($after - $before)) Cyan
Say "Een herstart maakt het effect pas echt goed zichtbaar." Gray
if ((Read-Host "`nTv nu herstarten? (j/n)") -match '^[jJyY]') { & $adb -s $serial reboot; Say "Tv herstart..." Yellow }
Say "`nTerugdraaien kan altijd: start TV-Opruimen opnieuw en kies H." Gray
Read-Host "`nDruk op Enter om te sluiten"
