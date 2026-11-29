# TV-Scan-PC — Endless
# Verbindt via het netwerk met je Android-tv (ADB), installeert en start TV-Scan
# en haalt het rapport plus extra systeeminformatie op naar een map op je bureaublad.
# Er wordt niets verwijderd of veranderd aan je tv (alleen TV-Scan wordt geïnstalleerd).

$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$here = Split-Path -Parent $MyInvocation.MyCommand.Path
$Host.UI.RawUI.WindowTitle = 'TV-Scan-PC'

function Say($t, $c = 'White') { Write-Host $t -ForegroundColor $c }
function Stop-Here($t) { Say "`n$t" Red; Read-Host "`nDruk op Enter om te sluiten"; exit 1 }

Say "==============================================" Cyan
Say "  TV-Scan-PC  —  je Android-tv uitlezen" Cyan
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
Say "Op de tv moet 'Netwerk-foutopsporing' (of 'Draadloze foutopsporing') aan staan — zie LEESMIJ.txt.`n" Gray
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

$model = ((Sh 'getprop ro.product.manufacturer') + ' ' + (Sh 'getprop ro.product.model')).Trim()
$android = (Sh 'getprop ro.build.version.release').Trim()
Say "Tv: $model (Android $android)" Cyan

$stamp = Get-Date -Format 'yyyy-MM-dd_HHmm'
$safe = ($model -replace '[^A-Za-z0-9._-]+', '-')
$out = Join-Path ([Environment]::GetFolderPath('Desktop')) "TV-Scan_${safe}_$stamp"
New-Item -ItemType Directory -Force -Path $out | Out-Null
$raw = Join-Path $out 'systeem'
New-Item -ItemType Directory -Force -Path $raw | Out-Null

# ---------- 3. TV-Scan installeren en laten scannen ----------
$apk = Join-Path $here 'TV-Scan.apk'
if (Test-Path $apk) {
    Say "TV-Scan installeren op de tv..." Yellow
    & $adb -s $serial install -r -g $apk 2>&1 | Out-Host
    Sh 'appops set nl.endless.tvscan GET_USAGE_STATS allow' | Out-Null
    Sh 'rm -f /sdcard/Android/data/nl.endless.tvscan/files/tvscan_*' | Out-Null
    Say "TV-Scan starten (je ziet hem op de tv bezig)..." Yellow
    Sh 'am start -n nl.endless.tvscan/.MainActivity --ez autoscan true' | Out-Null
    $found = $false
    for ($i = 0; $i -lt 90 -and -not $found; $i++) {
        Start-Sleep -Seconds 2
        $ls = Sh 'ls /sdcard/Android/data/nl.endless.tvscan/files/ 2>/dev/null'
        if ($ls -match 'tvscan_.*\.json') { $found = $true }
    }
    if ($found) {
        Start-Sleep -Seconds 2
        & $adb -s $serial pull /sdcard/Android/data/nl.endless.tvscan/files/. $out 2>&1 | Out-Null
        Say "Rapport van TV-Scan opgehaald." Green
    } else { Say "TV-Scan gaf binnen 3 minuten geen rapport; de systeeminformatie hieronder wordt wel verzameld." Yellow }
} else { Say "TV-Scan.apk staat niet naast dit programma; alleen systeeminformatie wordt verzameld." Yellow }

# ---------- 4. Extra systeeminformatie (alleen lezen) ----------
$dumps = [ordered]@{
    'getprop'              = 'getprop'
    'apps-alle'            = 'pm list packages -f -i'
    'apps-vooraf'          = 'pm list packages -s'
    'apps-zelf'            = 'pm list packages -3'
    'apps-uitgeschakeld'   = 'pm list packages -d'
    'app-groottes'         = 'dumpsys diskstats'
    'geheugen-per-app'     = 'dumpsys meminfo'
    'processen'            = 'ps -A -o PID,RSS,NAME 2>/dev/null || ps'
    'cpu'                  = 'dumpsys cpuinfo'
    'top'                  = 'top -n 1 -b 2>/dev/null || top -n 1'
    'opslag'               = 'df -h 2>/dev/null || df'
    'scherm'               = 'dumpsys display'
    'instellingen-global'  = 'settings list global'
    'instellingen-secure'  = 'settings list secure'
    'instellingen-system'  = 'settings list system'
    'gebruik'              = 'dumpsys usagestats'
    'achtergrondtaken'     = 'dumpsys activity services'
    'opstart-ontvangers'   = 'cmd package query-receivers --brief -a android.intent.action.BOOT_COMPLETED 2>/dev/null'
    'codecs-systeem'       = 'cat /vendor/etc/media_codecs*.xml /system/etc/media_codecs*.xml /odm/etc/media_codecs*.xml 2>/dev/null'
    'thermisch'            = 'dumpsys thermalservice 2>/dev/null'
}
$n = 0
foreach ($k in $dumps.Keys) {
    $n++
    Write-Progress -Activity 'Systeeminformatie verzamelen' -Status $k -PercentComplete ($n * 100 / $dumps.Count)
    Sh $dumps[$k] | Out-File -Encoding utf8 (Join-Path $raw "$k.txt")
}
Write-Progress -Activity 'Systeeminformatie verzamelen' -Completed

@"
TV-Scan-PC — $model — Android $android — $stamp
Verbonden via: $serial
Map met ruwe systeemgegevens: systeem\
Geef het zip-bestand aan Claude voor advies.
"@ | Out-File -Encoding utf8 (Join-Path $out 'LEES-DIT.txt')

# ---------- 5. Inpakken ----------
$zipOut = "$out.zip"
Compress-Archive -Path (Join-Path $out '*') -DestinationPath $zipOut -Force
Say "`n==============================================" Green
Say " Klaar! Upload dit bestand naar Claude:" Green
Say "   $zipOut" White
Say "==============================================" Green
Say "`nDe verbinding met de tv blijft open voor later opruimen. Zet 'Netwerk-foutopsporing' op de tv uit als je klaar bent." Gray
Start-Process explorer.exe "/select,`"$zipOut`""
Read-Host "`nDruk op Enter om te sluiten"
