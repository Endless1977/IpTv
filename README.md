<img src="www/img/wapen.png" alt="Wapen van Endless" width="110" align="right">

# 📺 Kijkdoos

**Films, series en live-tv op één plek — gratis bronnen én je eigen IPTV-abonnement, op Android (telefoon en tv), Windows en in de browser.**

Kijkdoos zet alles wat je kunt kijken overzichtelijk bij elkaar: rechtenvrije films en series van het Internet Archive,
duizenden gratis tv-zenders van [iptv-org](https://github.com/iptv-org/iptv) en de films, series en zenders van je eigen
Xtream- of M3U-abonnement. Met posters, sterren, programmagids, terugkijken, hervatten, ondertitels, downloaden en casten naar de tv.

[⬇ **Download** (Android .apk / Windows .exe)](https://github.com/Endless1977/IpTv/releases/latest) &nbsp;·&nbsp;
[🌐 **Web-versie**](https://endless1977.github.io/IpTv/) &nbsp;·&nbsp;
Een Endless-productie, verder ontwikkeld door [Darude91](https://github.com/Darude91/Regtur)

![Kijkdoos — startscherm](docs/screenshots/films.png)

## In het kort
- 🎬 **Films · Series · Live TV · Laatst gekeken** — rijen met posters, sterren en jaartal, een grote uitgelichte titel met samenvatting en achtergrond
- 🆓 **Gratis bronnen** — Internet Archive (films, series, kinder- en animatiefilms, tekenfilms, Blender-films), iptv-org en Free-TV
- 🔑 **Je eigen abonnement** — Xtream Codes of M3U; wordt automatisch ingedeeld in films, series (met seizoenen) en zenders
- 📅 **Programmagids en terugkijken** — per zender, inclusief "vanaf begin" (Xtream met `tv_archive`)
- ⏯ **Hervatten en voortgang** — rode balk per aflevering, ✓ Bekeken, knop *Hervat / Volgende*, automatisch de volgende aflevering
- 💬 **Ondertitels** — Nederlands, anders Engels (via OpenSubtitles als de stream er zelf geen heeft)
- ⬇ **Downloaden** — films en hele seizoenen offline kijken
- 📺 **Casten** — vanaf telefoon of Windows naar Chromecast / Google TV, zonder koppelcode
- 🔎 **Zoeken, sorteren en filteren** — per categorie op titel, jaar, sterren, Rotten Tomatoes of laatst toegevoegd; filters op decennium, beoordeling, genre en taal
- ▶ **Afspelen zoals jij wilt** — ingebouwde speler of mpv (standaard), VLC, MX Player, Just Player, Kodi, PotPlayer …
- 🕹 **Gemaakt voor de afstandsbediening** — TV-modus, zappen met ▲▼ en cijfertoetsen
- ⚡ **Lichte modus** — herkent oude of trage Android-tv's zelf en laat ze soepel lopen

## Screenshots
| | |
|---|---|
| **Series** | **Afleveringen met voortgang** |
| ![Series](docs/screenshots/series.png) | ![Afleveringen](docs/screenshots/serie-afleveringen.png) |
| **Categorie: sorteren en filteren** | **Live TV** |
| ![Categorie](docs/screenshots/categorie-sorteren.png) | ![Live TV](docs/screenshots/live-tv.png) |
| **Programmagids en terugkijken** | **Instellingen** |
| ![Programmagids](docs/screenshots/programmagids.png) | ![Instellingen](docs/screenshots/instellingen.png) |
| **iptv-org kanaalkiezer** | **Lichte modus op een oude Android-tv** |
| ![Kanaalkiezer](docs/screenshots/iptv-org-kiezer.png) | ![Lichte modus](docs/screenshots/lichte-modus-tv.png) |

<img src="docs/screenshots/mobiel.png" alt="Kijkdoos op een telefoon" width="260">

<sub>Screenshots gemaakt met voorbeelddata; posters en zenderlogo's zijn nagemaakt.</sub>

## Installeren
| Platform | Zo doe je het |
|---|---|
| **Android (telefoon/tablet)** | Download `Kijkdoos.apk` uit [Releases](https://github.com/Endless1977/IpTv/releases/latest) en installeer hem (sta "onbekende bronnen" toe). |
| **Android TV / Google TV / Fire TV** | Zet de APK op de tv met de app *Downloader* of *Send Files to TV*. Kijkdoos verschijnt daarna op het startscherm. |
| **Windows** | `Kijkdoos-Setup-….exe` (installer) of `Kijkdoos-Portable-….exe` (zonder installatie). mpv wordt meegeleverd. |
| **Browser** | Open de [web-versie](https://endless1977.github.io/IpTv/) in Chrome of Edge en kies *Installeren* / *Toevoegen aan startscherm*. |

De Android- en Windows-app hebben geen browserbeperkingen (CORS, http-streams) en tonen dus meer zenders dan de web-versie.

> Stond er al een Kijkdoos-APK van een andere bron op je toestel? Verwijder die eerst: Android installeert niet over een app die met een andere sleutel is ondertekend.

## Aan de slag
1. **Abonnement toevoegen** — ⚙ → *IPTV-abonnementen*: kies *Xtream Codes* (server, gebruikersnaam, wachtwoord) of *M3U-link*. Inloggegevens blijven alleen op je toestel.
2. **Gratis bronnen kiezen** — ⚙ → *Gratis bronnen*: zet Internet Archive, iptv-org en Free-TV aan of uit.
3. **Meer zenders** — ⚙ → *Kanalen kiezen…* opent de iptv-org kanaalkiezer met alle categorieën, landen (met provincies en steden), talen, regio's en platforms zoals Samsung TV Plus, Pluto TV en Rakuten.
4. **Kijken** — tik op een titel. Bij series zie je per seizoen alle afleveringen met je voortgang; bij zenders de programmagids.

## Functies in detail

### Bronnen
- **Internet Archive** — duizenden rechtenvrije speelfilms, tv-series en tekenfilms (on demand), met rijen voor kinder- en familiefilms, animatiefilms, kinder-tv, tekenfilms en sprookjes, plus de open films van Blender. Bij elke titel wordt het grootste (= beste) mp4-bestand gekozen.
- **iptv-org** — vaste schakelaars voor film-, serie-, klassieke, animatie-, kinder-, familie- en comedykanalen en Nederlandse zenders (documentaires, Nederlandstalig en België staan standaard uit).
- **iptv-org kanaalkiezer** — extra lijsten rechtstreeks uit de originele repo [iptv-org/iptv](https://github.com/iptv-org/iptv). De catalogus wordt live gelezen uit `PLAYLISTS.md` en de map `streams/`; `www/iptv-catalog-data.js` is alleen een reservekopie (bijwerken: `node scripts/build-iptv-catalog.js <pad-naar-iptv-org/iptv>`). Lijsten die al via een vaste schakelaar aan staan, worden niet dubbel geladen.
- **Free-TV** — gecureerde lijst met legale gratis zenders (standaard uit).

### Abonnementen
- **Xtream Codes** en **M3U** — films, series (met seizoenen en afleveringen) en zenders worden automatisch ingedeeld. Een verlopen of niet-werkend abonnement toont niets.
- **Snel opstarten** — de catalogus wordt bewaard en is meteen zichtbaar; op de achtergrond wordt hij bijgewerkt en de lijst verspringt alleen als er echt iets veranderd is.
- **Uitgelicht** — samenvatting, brede achtergrond en speelduur worden bij je provider opgehaald.

### Zoeken, sorteren en filteren
- Tik op een rijtitel of **Meer ›** voor de hele categorie (ook duizenden titels).
- **Sorteren:** populair, titel A→Z / Z→A, jaar (nieuw/oud), sterren (hoog/laag), Rotten Tomatoes, laatst toegevoegd.
- **Filteren:** zoeken binnen de categorie, decennium, minimale beoordeling, genre.
- **🌐 Taalfilter** bovenin — herkent de taal uit iptv-org, Internet Archive en labels als `NL |`, `[DE]`, `UK:`.
- **☰ Categorieën-menu** — alle categorieën en genres van het huidige tabblad, met zoekveld.
- **Beoordelingen** — sterren van Internet Archive en je provider; Rotten Tomatoes en IMDb via een gratis [OMDb-sleutel](https://www.omdbapi.com/apikey.aspx) (⚙ → Beoordelingen).

### Weergave
- **Altijd een plaatje** — posters worden klein ingeladen (sneller); ontbreekt er een, dan zoekt Kijkdoos er zelf een (iTunes), en anders staat er een kleurvlak met initialen.
- **Hoogste kwaliteit** — de webspeler kiest bij HLS de hoogste bitrate; mpv (Windows) start met `--hls-bitrate=max` en een grote buffer.
- **Onderbalk** — status, *Afspelen*, *Laatst gekeken*, *⚡ Licht*, *Instellingen* en volledig scherm.

### Lichte modus (oude Android-tv's)
⚙ → *Lichte modus* (Automatisch / Aan / Uit) of de knop **⚡ Licht** in de onderbalk. Zet gloed, vervaging, animaties en grote plaatjes uit
en laadt minder kaarten tegelijk. *Automatisch* gaat aan bij Android 9 of ouder, een oude WebView (Chrome < 90), ≤ 2 GB geheugen,
weinig processorkernen, of als het beeld bij het opstarten merkbaar hapert (< 35 fps). In de instellingen staat waarom hij aan staat.

### Standaardspeler: mpv
Kijkdoos speelt standaard af in **mpv**:
- **Android (telefoon/tablet):** *mpv for Android* (`is.xyz.mpv`)
- **Android TV / Google TV / Fire TV:** *MPVNova* (`app.mpvnova.player`, [GitHub-releases](https://github.com/Laskco/mpvNova/releases)). De app herkent zelf of het een tv is; staat MPVNova er niet op maar mpv wel, dan wordt mpv gebruikt.
- **Windows:** de meegeleverde `mpv.exe` (in installer en portable .exe); anders een gevonden mpv.
- Is de speler niet geïnstalleerd, dan biedt Kijkdoos de installatiepagina aan of speelt hij met de webspeler.
- **Uitzondering: live tv** opent altijd in de webspeler (Windows én Android), zodat 📅 Gids en ⏪ Terugkijken in de speler beschikbaar zijn. Films en series gaan nog steeds naar mpv. Wil je een zender toch in mpv, gebruik dan de knop ↗ op de zenderpagina.
- Uitzetten of een andere speler kiezen kan bij ⚙ → Speler. De browser-versie blijft de webspeler gebruiken.
- Hervatten, ondertitels (OpenSubtitles) en automatisch de volgende aflevering werken ook met mpv/MPVNova.

### Externe spelers & volgende aflevering
Kies bij ⚙ een externe speler (Windows: VLC, mpv, MPC-HC, PotPlayer…; Android: VLC, mpv, MX Player, Just Player, Kodi…).
Start je een aflevering vanuit een serie, dan gaat de speler automatisch door met de volgende:
- **Windows (VLC/mpv/…):** Kijkdoos geeft een afspeellijst met de gekozen en alle volgende afleveringen mee.
- **Android:** MX Player krijgt de hele lijst; bij VLC, mpv en Just Player start Kijkdoos de volgende aflevering zodra de speler meldt dat de vorige uit is. Geeft een speler dat niet door, dan vraagt Kijkdoos of de volgende mag starten.

### Live TV zappen & afstandsbediening (Android TV)
Start een zender uit een groep, dan zit de hele groep in een zapper:
- **▲ / ▼** (of kanaal +/−, PageUp/PageDown): volgende / vorige zender · **cijfertoetsen**: direct naar zendernummer
- **OK**: zenderlijst openen (kies met ▲ ▼, OK om te schakelen, Terug om te sluiten)
- Externe speler (Windows): de hele groep gaat als afspeellijst mee; zap met "volgende/vorige" in VLC/mpv
- Menu's en instellingen zijn volledig met de pijltjes en OK te bedienen; TV-modus staat aan op Android TV (⚙ → TV-modus)

### Instellingen/menu's met de afstandsbediening
Zodra een scherm (instellingen, detail, raster, menu) open is, wordt de achtergrond vergrendeld en gaat de focus naar binnen; pijltjes werken dan altijd, ook als TV-modus niet automatisch herkend is. Zet anders in ⚙ "TV-modus" op **Aan**.

### Hervatten & ondertitels
- **Ingebouwde speler:** onthoudt per film/aflevering waar je gebleven bent (ook na een dag of herstart) en springt daar zelf naar toe. Knoppen tonen "⏵ Hervatten (12:34)" en "Van begin af"; afleveringen tonen hun hervat-tijd. Uitgekeken (laatste ~3%) telt als klaar.
- **Externe speler Android:** Kijkdoos geeft de opgeslagen positie mee (MX Player, VLC, Just Player, mpv) en bewaart wat de speler bij stoppen terugmeldt.
- **Externe speler Windows:** mpv start met `--save-position-on-quit`, VLC met `--qt-continue=2` (zelf hervatten).
- **Ondertitels:** ingebouwde speler zet Nederlands aan, anders Engels (niet als de titel al Nederlands gesproken is). mpv krijgt `--slang=nl,nld,dut,en,eng`, VLC `--sub-language=nl,en`. Op Android bepaalt de externe speler zelf: stel daar in MX/VLC de voorkeurstaal ondertitels in op Nederlands, dan Engels. **mpv for Android en MPVNova** kunnen na het starten niet bevraagd worden: Kijkdoos zet daar direct een Nederlandse OpenSubtitles-ondertitel aan (een Engelse wordt alleen toegevoegd). Voor ingebouwde Nederlandse sporen: zet in de mpv-app bij instellingen → mpv.conf de regel `slang=nl,nld,dut,en,eng`. **Windows-mpv en de webspeler** kijken ~9 s na het starten of er een Nederlands ondertitelspoor is; zo niet, dan wordt de OpenSubtitles-ondertitel toegevoegd en aangezet.

### Ondertitels via OpenSubtitles
Er zit een standaard-API-sleutel in de app; een eigen sleutel kan bij ⚙ → "Ondertitels (OpenSubtitles)". Heeft een stream geen eigen ondertitels, dan zoekt Kijkdoos Nederlands, anders Engels, en zet die aan. Gevonden ondertitels worden lokaal bewaard (telt dus maar één download). Ingebouwde speler: altijd; Windows: mpv/VLC bij losse films en afleveringen; Android: MX Player/Just Player/VLC voor de eerste titel.

### Downloads (offline kijken)
Bij elke film en aflevering staat een **⬇**-knop (bij een serie ook "Hele seizoen downloaden"). Gedownloade titels spelen ook zonder internet, in de ingebouwde én in de externe speler. Overzicht, voortgang, pauzeren/hervatten en verwijderen via de **⬇**-knop bovenin.
- **Windows:** bestanden komen in de app-map (`%APPDATA%\Kijkdoos\downloads`); in het overzicht opent een knop die map. Afgebroken downloads hervatten.
- **Android/Android TV:** opslag in de app-map van het toestel (geen toestemming nodig). Externe spelers krijgen het bestand via een FileProvider (`scripts/patch-android.py` regelt dat). Downloads lopen zolang de app open is; daarna kun je ze hervatten.
- **Browser:** opgeslagen in IndexedDB (handig voor kleine bestanden; vereist CORS of proxy).
- Livezenders en HLS-streams (.m3u8) kunnen niet gedownload worden.

### Casten (telefoon en Windows → tv)
Bij elke film, aflevering en zender staat **📺** (ook in de speler zelf). Er is **geen koppelcode** nodig: de apparaten worden vanzelf gevonden.
- **Android-telefoon/tablet én Android TV:** de knop is altijd te zien. Kies je Chromecast / Google TV / Android TV met Cast in de lijst; de stream speelt dan op de tv en je toestel wordt de afstandsbediening (balk onderin: pauze, ±30 s, ander apparaat, stop). Lukt het niet, dan zegt Kijkdoos waarom (bijv. ontbrekende Google Play-services).
- **Windows:** Kijkdoos zoekt zelf Chromecasts / Google TV's in je netwerk (mDNS) en praat er direct mee via het Cast-protocol — zonder extra programma's. Wordt er niets gevonden: controleer of pc en tv op hetzelfde netwerk zitten en of de Windows-firewall de app toestaat in het privénetwerk.
Positie wordt onthouden en bij een serie gaat de volgende aflevering automatisch door. Cast gebruikt de standaard mediaspeler van Google: .mp4/.m3u8 werken het best; sommige .mkv/.ts-streams kan de tv niet afspelen. Gedownloade bestanden worden vanaf de originele stream gecast.
Techniek: Android `scripts/android/CastPlugin.java` + `CastOptionsProvider.java` (`patch-android.py` voegt `play-services-cast-framework` en de manifest-regel toe); Windows `electron/cast.js`.

### Programmagids & terugkijken (Xtream Codes)
Live-zenders hebben een **📅**-knop (op de kaart, in de speler en met toets G/Info/Guide op de afstandsbediening). De gids toont per dag wat er loopt, met "Nu / Straks". Programma's die de provider heeft opgeslagen krijgen **⏪ Terugkijken**; het huidige programma heeft ook **⏮ Vanaf begin**. Werkt als je provider `tv_archive` aanbiedt (Xtream). De terugkijk-link is `…/timeshift/<gebruiker>/<wachtwoord>/<minuten>/<JJJJ-MM-DD:UU-MM>/<id>.m3u8`; start dat niet, kies dan bij ⚙ "Terugkijken: formaat" voor `ts`. M3U-lijsten zonder Xtream hebben geen gids.

### Series per genre
Series staan zowel per categorie van je aanbieder als in genre-rijen (Drama, Romantiek, Thrillers, Misdaad, Actie, …), gebaseerd op de genre-gegevens die de aanbieder per serie meegeeft. Een genre-rij verschijnt vanaf 8 series.

### Categorieën-menu
Bovenin staat naast de taalknop een **☰ Categorieën**-menu: alle categorieën en genres van het huidige tabblad (Films / Series / Live TV), met zoekveld. Kies er één om hem als raster te openen. Genre-rijen staan op Series nu tussen de aanbiedercategorieën verspreid, net als bij Films.

### Laatst gekeken
Het tabblad **Laatst gekeken** toont per soort (films, series, zenders) wat je het laatst hebt afgespeeld (max. 60, alleen op dit apparaat bewaard). Klik een kaart om opnieuw te openen/af te spelen.

## Web-versie met proxy (optioneel)
Veel IPTV-servers blokkeren browsers. Draai `python3 proxy.py` (bijv. op een Raspberry Pi) en
open `http://<pi-ip>:8090/`, of vul `http://<pi-ip>:8090/proxy?url=` in bij ⚙ → CORS-proxy.

## Zelf bouwen
Elke push naar `main` bouwt via GitHub Actions (`.github/workflows/main.yml`) automatisch:
- de **web-versie** → GitHub Pages
- de **Windows-app** (Electron, met mpv) → `Kijkdoos-Setup-*.exe` en `Kijkdoos-Portable-*.exe`
- de **Android-app** (Capacitor, telefoon én Android TV) → `Kijkdoos.apk`

en zet de bestanden in [Releases → latest](https://github.com/Endless1977/IpTv/releases/latest).
Met de secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` en `ANDROID_KEY_PASSWORD` wordt de APK ondertekend; anders wordt het een debug-build.

Lokaal: `npm install && npm start` (Windows-app) of `npx cap add android && python3 scripts/patch-android.py android build/icon.png && npx cap sync android`.

| Map / bestand | Inhoud |
|---|---|
| `www/` | De app zelf (HTML, CSS, JavaScript) — draait in de browser, Electron en Capacitor |
| `www/iptv-catalog.js` | Leest de iptv-org catalogus (`PLAYLISTS.md` + `streams/`) |
| `electron/` | Windows: venster, externe spelers, downloads (`download.js`), casten (`cast.js`) |
| `scripts/android/` | Android-plugins: externe speler, casten, `MainActivity` |
| `scripts/patch-android.py` | Zet Android TV-ondersteuning, iconen, FileProvider en Cast in het Android-project |
| `proxy.py` | Optionele web-server + CORS-proxy voor de browser-versie |

## Credits
- Idee, wapen en basis: **Endless** ([Endless1977](https://github.com/Endless1977))
- Verder ontwikkeld door **Darude91** ([Regtur](https://github.com/Darude91/Regtur)): downloads, casten, programmagids, hervatten, ondertitels, mpv, TV-modus en meer
- Zenderlijsten: [iptv-org/iptv](https://github.com/iptv-org/iptv) (CC0) en [Free-TV/IPTV](https://github.com/Free-TV/IPTV) · Films en series: [Internet Archive](https://archive.org)
- Spelers: [hls.js](https://github.com/video-dev/hls.js), [mpv](https://mpv.io)

> Kijkdoos levert zelf geen content; het speelt openbare gratis streams en jouw eigen abonnementen af.
