<img src="app/src/main/res/drawable/banner.png" width="240" align="right">

# TV-Scan

Kleine Android(-TV)-app van Endless die je tv uitleest en een rapport op de USB-stick zet, om te zien wat er te optimaliseren valt.
Er wordt **niets veranderd en niets verstuurd** — alleen gelezen en opgeslagen.

**Wat wordt uitgelezen:** merk/model, Android- en WebView-versie, processor, geheugen, opslag, beeldstanden en HDR,
welke video-/audioformaten in hardware werken (H.264, HEVC, VP9, AV1, Dolby Vision, Atmos-doorgifte …), netwerk (kabel/wifi, 2,4/5 GHz, signaal),
instellingen (animaties, screensaver, ontwikkelaarsopties) en alle apps met grootte, laatst gebruikt en of ze automatisch opstarten.

**Gebruik**
1. Download `TV-Scan.apk` uit [Releases → tv-scan](../../releases/tag/tv-scan) en installeer op de tv.
2. Steek een USB-stick in de tv, open TV-Scan, kies eventueel *Gebruikstoegang geven* (voor app-groottes en 'laatst gebruikt') en druk op **Scan starten**.
3. Het rapport staat op de stick in `Android/data/nl.endless.tvscan/files/` (of in de map die je zelf koos): een `.txt` om te lezen en een `.json` met alles.
