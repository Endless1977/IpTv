# TV-Apps — Endless
# Zet apps vanaf je pc op je Android-tv: KinoX (voorheen Kijkdoos) en Klankstroom (altijd de nieuwste van GitHub)
# of een eigen APK. Je kunt ook APK-bestanden op 'Start TV-Apps.bat' slepen.
# Een app die al geïnstalleerd is wordt bijgewerkt; je instellingen blijven bewaard.
param([string[]]$Files)

$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$ProgressPreference = 'SilentlyContinue'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$Host.UI.RawUI.WindowTitle = 'TV-Apps'

function Say($t, $c = 'White') { Write-Host $t -ForegroundColor $c }
function Stop-Here($t) { Say "`n$t" Red; Read-Host "`nDruk op Enter om te sluiten"; exit 1 }

Say "==============================================" Cyan
Say "  TV-Apps  —  apps vanaf je pc op de tv zetten" Cyan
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

$catalog = @(
    [pscustomobject]@{ Name = 'KinoX';       Pkg = 'nl.regtur.kinox';        Url = 'https://github.com/Endless1977/IpTv/releases/download/latest/KinoX.apk'; Old = 'nl.regtur.kijkdoos'; OldName = 'Kijkdoos' }
    [pscustomobject]@{ Name = 'Klankstroom'; Pkg = 'nl.endless.klankstroom'; Url = 'https://github.com/Endless1977/MusicPlayer/releases/latest/download/Klankstroom.apk' }
)
$dl = Join-Path $env:TEMP 'TV-Apps'
New-Item -ItemType Directory -Force -Path $dl | Out-Null

function Get-Apk($app) {
    $f = Join-Path $dl ($app.Name + '.apk')
    Say "  Nieuwste $($app.Name) downloaden van GitHub..." Yellow
    try { Invoke-WebRequest -UseBasicParsing $app.Url -OutFile $f; return $f }
    catch { Say "  Downloaden mislukt: $($_.Exception.Message)" Red; return $null }
}

function Install-Apk([string]$file, [string]$name, [string]$pkg) {
    Say "  $name installeren op de tv (kan een minuut duren)..." Yellow
    $r = (& $adb -s $serial install -r -g $file 2>&1) -join ' '
    if ($r -match 'Success') { Say "  ✓ $name staat op de tv" Green }
    elseif ($r -match 'UPDATE_INCOMPATIBLE|signatures do not match') {
        if (-not $pkg -and $r -match 'Package (\S+) signatures') { $pkg = $Matches[1] }
        Say "  Er staat al een $name op de tv die met een andere sleutel is gemaakt (bijv. een oudere versie van iemand anders)." Yellow
        if ((Read-Host "  Oude versie verwijderen en deze installeren? Instellingen in die app gaan dan verloren (j/n)") -match '^[jJyY]') {
            & $adb -s $serial uninstall $pkg 2>&1 | Out-Null
            $r = (& $adb -s $serial install -g $file 2>&1) -join ' '
            if ($r -match 'Success') { Say "  ✓ $name staat op de tv" Green } else { Say "  ✗ Mislukt: $r" Red; return }
        } else { return }
    }
    elseif ($r -match 'NO_MATCHING_ABIS') { Say "  ✗ $name werkt niet op deze tv (de tv is 32-bit, de app niet)." Red; return }
    elseif ($r -match 'OLDER_SDK') { Say "  ✗ $name vraagt een nieuwere Android-versie dan deze tv heeft." Red; return }
    else { Say "  ✗ Mislukt: $r" Red; return }
    if ($pkg) {
        if ((Read-Host "  $name nu openen op de tv? (j/n)") -match '^[jJyY]') {
            Sh "monkey -p $pkg -c android.intent.category.LEANBACK_LAUNCHER 1" | Out-Null
        }
    }
}

# ---------- Gesleepte bestanden ----------
$Files = @($Files | Where-Object { $_ -and (Test-Path $_) -and $_ -match '\.apk$' })
if ($Files.Count) {
    foreach ($f in $Files) { Install-Apk $f ([IO.Path]::GetFileNameWithoutExtension($f)) '' }
    Read-Host "`nKlaar. Druk op Enter om te sluiten"; exit 0
}

# ---------- Menu ----------
while ($true) {
    $pk = (Sh 'pm list packages') -replace '^package:', ''
    Say "`nWat wil je op de tv zetten?" Cyan
    for ($i = 0; $i -lt $catalog.Count; $i++) {
        $a = $catalog[$i]
        $st = if ($pk -contains $a.Pkg) { 'staat erop — bijwerken naar nieuwste' } else { 'nog niet geïnstalleerd' }
        Say ("  {0}. {1}  ({2})" -f ($i + 1), $a.Name, $st)
    }
    Say "  A. Allebei"
    Say "  E. Eigen APK-bestand kiezen..."
    Say "  Q. Stoppen"
    $k = (Read-Host "`nKeuze").Trim().ToUpper()
    if ($k -eq 'Q' -or $k -eq '') { break }
    $todo = @()
    if ($k -eq 'A') { $todo = $catalog }
    elseif ($k -match '^\d+$' -and [int]$k -ge 1 -and [int]$k -le $catalog.Count) { $todo = @($catalog[[int]$k - 1]) }
    elseif ($k -eq 'E') {
        Add-Type -AssemblyName System.Windows.Forms
        $dlg = New-Object System.Windows.Forms.OpenFileDialog
        $dlg.Filter = 'Android-app (*.apk)|*.apk'; $dlg.Multiselect = $true; $dlg.Title = 'Kies een of meer APK-bestanden'
        if ($dlg.ShowDialog() -eq 'OK') { foreach ($f in $dlg.FileNames) { Install-Apk $f ([IO.Path]::GetFileNameWithoutExtension($f)) '' } }
        continue
    }
    foreach ($a in $todo) {
        $f = Get-Apk $a
        if (-not $f) { continue }
        Install-Apk $f $a.Name $a.Pkg
        # oude versie onder een andere naam (bijv. Kijkdoos -> KinoX) opruimen
        if ($a.Old -and ($pk -contains $a.Old)) {
            if ((Read-Host "  De oude $($a.OldName) staat ook nog op de tv. Verwijderen? (j/n)") -match '^[jJyY]') {
                & $adb -s $serial uninstall $a.Old 2>&1 | Out-Null; Say "  ✓ Oude $($a.OldName) verwijderd" Green
            }
        }
    }
}
Say "`nTot de volgende keer!" Gray
