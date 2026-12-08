# Poetry App
### Cyfrowa przestrzeń do słuchania, czytania i odkrywania poezji

**Status.** Demonstracyjne MVP działa na QNAP. Etapy 19.7, 19.8, 19.8.1,
19.9 i 19.9.1 wdrożono i odebrano. Etap 19.8.1 przeszedł 20 z 20 testów
odbioru. Import 19.9 jest zakończony. Publikacja demonstracyjnych napisów
w etapie 19.10 czeka na odsłuch kontrolny właściciela.

[Demonstracja](https://workdone.qzz.io/) ·
[Zakres MVP](#zakres-demonstracyjnego-mvp) ·
[Roadmapa](ROADMAP.md) ·
[Rejestr wymagań](docs/PRODUCT_BACKLOG.md) ·
[Checklista przed prezentacją](#checklista-przed-prezentacją) ·
[Dokumentacja wdrożeniowa](#deployment-qnap)

## O projekcie

Poetry App to platforma internetowa służąca popularyzacji poezji poprzez
interpretacje aktorskie, nagrania audio i wideo, teksty literackie i tłumaczenia.
Projekt łączy katalog utworów i twórców z odtwarzaniem multimediów oraz
prezentacją tekstu powiązanego z czasem nagrania.

Celem jest ułatwienie dostępu do literatury zarówno odbiorcom indywidualnym,
jak i nauczycielom, uczniom, bibliotekom oraz instytucjom kultury. Docelowy
katalog ma umożliwiać odkrywanie poezji także bez znajomości tytułu utworu
lub nazwiska autora: według epoki, tematyki, języka, kontekstu edukacyjnego
i emocji.

## Misja

Zwiększenie dostępności poezji oraz wspieranie edukacji literackiej przez
połączenie słowa, interpretacji aktorskiej i technologii cyfrowych.

## Główne założenia

- Czytelny, responsywny interfejs skoncentrowany na treści i interpretacji.
- Katalog poetów, wykonawców, utworów i nagrań z jednoznacznymi powiązaniami.
- Odtwarzanie nagrań oraz prezentacja tekstów
  i tłumaczeń, w tym synchronizacja na podstawie zweryfikowanych czasów.
- Stopniowa rozbudowa katalogu edukacyjnego i kolekcji redakcyjnych.
- Samodzielne zarządzanie treścią przez redakcję po wdrożeniu CMS.

## Dla kogo powstaje aplikacja?

Odbiorcy indywidualni, uczniowie i studenci, nauczyciele, miłośnicy literatury,
twórcy, biblioteki i instytucje kultury. Współpraca z partnerami edukacyjnymi
oraz zakres materiałów zostaną ustalone w kolejnych etapach.

## Jak działa demonstracyjne MVP?

Ekran główny zachowuje kolejność: Wiersz na dziś, Poeci, Artyści, Wybrane dla
Ciebie. Wyróżniony film można odtworzyć na miejscu. Kafle twórców prowadzą do
profili, a kafle polecanych materiałów do stron nagrań.

Biblioteka prezentuje opublikowane nagrania, a wyszukiwarka filtruje pobrane
metadane utworów, nagrań i twórców. Strona nagrania obsługuje odtwarzanie
oraz opcjonalny przewijany tekst. Dostępne ścieżki PL/EN wybierane są
oddzielnie od języka interfejsu.

## Kierunek wizualny

Stonowana kolorystyka, czytelna typografia i ograniczenie liczby bodźców
wizualnych. Ergonomia odtwarzania i kolekcji może wykorzystywać wzorce znane
z aplikacji multimedialnych, przy zachowaniu własnej identyfikacji i układu
dostosowanego do odbioru poezji.

## Status projektu

### Zakres demonstracyjnego MVP

| Obszar | Stan |
| --- | --- |
| Ekran główny | Wyróżniony materiał, poziome kafle twórców i nagrań |
| Katalog | Poeci, artyści, utwory i przypisane nagrania; PostgreSQL |
| Biblioteka i wyszukiwarka | Przeglądanie opublikowanych materiałów, filtrowanie metadanych |
| Multimedia | Lokalne MP3/MP4 (HTTP Range), dopuszczone zewnętrzne MP3, widoczny odtwarzacz YouTube |
| Tekst nagrania | Wybór napisów PL/EN, podświetlanie i automatyczne przewijanie wersów |
| Edukacja | Sześć kategorii, listy propozycji i powiązania z dostępnymi nagraniami |
| Ulubione | Strona informacyjna, bez zapisu |
| Dostępność | Responsywność, obsługa klawiatury w wybranych komponentach, stany błędów |
| Infrastruktura | Docker Compose, QNAP, Nginx, Cloudflare Tunnel, CI i publikacja obrazów |

Demonstracyjne napisy bez czasów poszczególnych wersów są podświetlane
orientacyjnie według pozycji odtwarzania i mają oznaczenie „Synchronizacja
orientacyjna”. Ścieżki z kompletem czasów korzystają z zapisanych znaczników.
Wybór „Wybrane dla Ciebie” nie jest algorytmiczną
personalizacją. Wyróżniony materiał nie jest automatycznie zmieniany codziennie.

### Poza zakresem MVP

- Panel administracyjny, role redakcyjne i proces zatwierdzania publikacji.
- Pełny interfejs PL/EN oraz edycja tłumaczeń i czasów napisów.
- Globalny miniodtwarzacz i precyzyjna synchronizacja napisów PL/EN po uzyskaniu finansowania.
- Kolekcje epokowe i tematyczne, odkrywanie poezji według emocji.
- Rozbudowane materiały edukacyjne i zapisywanie ulubionych.

## Etapy rozwoju

Plan dalszego rozwoju znajduje się w [ROADMAP.md](ROADMAP.md).
Uwagi do MVP oraz plan najbliższych prac zapisano w
[rejestrze wymagań](docs/PRODUCT_BACKLOG.md).

W odbiorze etapu 19.7 potwierdzono portrety na ekranie głównym i profilach,
właściwe proporcje, ikony zastępcze, responsywność i poziome przewijanie
kafelków oraz działanie dotychczasowych nagrań i napisów. Portret Mirona
Białoszewskiego został zaimportowany. [Instrukcja portretów](docs/CREATOR_PORTRAITS.md)

Etap 19.8 wdrożono i odebrano na QNAP. Import przeszedł 12 z 12 testów,
a katalog po archiwizacji przeszedł 9 z 9 testów. Opublikowano sześć filmów
i dziesięć portretów. Wycofano interpretacje Piotra Natera i Niny Brown.
W katalogu publicznym dostępna jest jedna wersja słuchowiska Broniewskiego.
Zachowano istniejące nagrania, napisy i powiązania.
[Procedura aktualizacji katalogu na QNAP](docs/CATALOG_IMPORT_19_8.md)

- 19.8.1 - nawigacja między twórcami, utworami i konkretnymi nagraniami,
  biografie i opisy z katalogu oraz publiczne adresy `/nagrania/{slug}`.
  Potwierdzono przekierowania starych adresów UUID i zachowanie dotychczasowego
  odtwarzania oraz napisów.
  [Wdrożenie i odbiór 19.8.1](docs/CATALOG_NAVIGATION_19_8_1.md)
- 19.9 i 19.9.1 - wdrożone i odebrane na QNAP. W trybie zgodnego odczytu
  dodano 14 prywatnych ścieżek `DRAFT` dla 7 nagrań (241 segmentów PL,
  242 EN, 483 łącznie). Każda ścieżka ma offset 0 i segmenty bez czasów.
  Ponowny import zwrócił 14 `UNCHANGED`, bez konfliktów i błędów.
  Snapshoty potwierdziły zachowanie wcześniejszych rekordów, a publiczne API
  pomijało nowe szkice. [Wyniki importu i weryfikacji](docs/TRANSCRIPT_IMPORT_19_9.md)
- 19.10 - Orientacyjna synchronizacja i publikacja napisów PL/EN.
  Obejmuje odsłuch kontrolny, udostępnienie zatwierdzonych tekstów i tłumaczeń
  oraz sprawdzenie podświetlania i automatycznego przewijania na komputerze
  i telefonie. [Procedura publikacji i checklista](docs/TRANSCRIPT_IMPORT_19_9.md#etap-1910---orientacyjna-synchronizacja-i-publikacja-napisów-plen)
- 19.11 - końcowy odbiór MVP.
- 20 - globalny miniodtwarzacz po MVP i uzyskaniu finansowania.
- 20.1 - precyzyjna synchronizacja napisów PL/EN po MVP i uzyskaniu finansowania.

Kolejne etapy opisuje roadmapa. Interfejs PL/EN (24) jest przedostatnim
etapem, a panel administratora (25) ostatnim.

### Zrealizowany etap UX — poziome kafelki (etap 17)

Kafle twórców i nagrań obsługują gesty, przewijanie, klawiaturę oraz stany
ładowania i błędów. Szczegóły znajdują się w
[historii etapu 17](#stage-17-swipeable-catalog-cards-on-the-home-page-frontend-only).

## Technologia i utrzymanie

Java 21, Spring Boot 4.0.2, Gradle Kotlin DSL, PostgreSQL, Flyway, React,
TypeScript, Vite, Docker Compose, Nginx, Cloudflare Tunnel i GitHub Actions.

Backend ma strukturę modularnego monolitu. Publiczne API służy do odczytu
opublikowanego katalogu. Pliki multimedialne są przechowywane poza bazą,
repozytorium i obrazami aplikacji. Obrazy są publikowane w GHCR. Testy
integracyjne backendu oraz kompilacja frontendu są częścią CI.

Środowisko demonstracyjne działa na QNAP.

### Checklista przed prezentacją

- [x] Potwierdzono odbiór etapu 19.7 na QNAP.
- [x] Potwierdzono wdrożenie i odbiór etapu 19.8 na QNAP.
- [x] Potwierdzono wdrożenie i odbiór etapu 19.8.1 na QNAP (20/20).
- [x] Potwierdzono wdrożenie i odbiór etapów 19.9 i 19.9.1 na QNAP.
- [ ] Odsłuchać nagrania, opublikować zaakceptowane napisy i sprawdzić oznaczenie
      synchronizacji orientacyjnej, podświetlanie oraz automatyczne przewijanie.
      [Checklista etapu 19.10](docs/TRANSCRIPT_IMPORT_19_9.md#checklista-odbioru-1910)
- [ ] Sprawdzić na telefonie katalog, wyszukiwanie, nawigację, odtwarzanie,
      zmianę języka napisów, pauzę i przewijanie.
- [ ] Uzgodnić zakres demonstracji oraz wyraźnie oddzielić funkcje dostępne
      od planowanych.

## Kierunek długofalowy

Dalszy rozwój obejmuje panel administracyjny, usprawnienie odtwarzania,
kolekcje tematyczne i wybór poezji według nastroju oraz rozbudowę Edukacji.

---

## Deployment (QNAP)

Poniższa sekcja zawiera **historię technicznych etapów 5–19.5** wraz z
instrukcjami i kryteriami odbioru obowiązującymi w chwili ich realizacji.
W szczególności ograniczenie odtwarzania wyłącznie do Biblioteki z etapu 11
zostało zniesione w etapie 15, a proste listy twórców z etapu 16 zostały
zastąpione poziomymi kafelkami w etapie 17. **Aktualny zakres** opisano
wyżej w „Zakresie demonstracyjnego MVP”.

The deployment uses a separate Compose project and the existing Docker network shared with the current Nginx and Cloudflare Tunnel. It does not define another reverse proxy, tunnel, or host port mapping.

### Files on the NAS

Keep the deployment files in:

`/share/CACHEDEV1_DATA/Container/poetryapp`

The Compose file uses a relative bind mount for PostgreSQL data, so the persistent database directory is:

`/share/CACHEDEV1_DATA/Container/poetryapp/postgres-data`

The Compose deployment mounts `incoming` read-only and `media` read-write into the backend. The import command and MP4 streaming endpoint use those mounts.

### Initial configuration

1. Copy `.env.example` to `.env`.
2. Set a long random `POSTGRES_PASSWORD`. Do not commit `.env` or share its contents.
3. Keep `CORS_ALLOWED_ORIGINS` aligned with the public origin configured later in the shared Nginx/Cloudflare setup.
4. Ensure the existing Docker network `poetrystream_shared-net` exists before starting this Compose project.

### Validate and start

Run these commands from the Poetry App deployment directory:

```sh
docker compose --env-file .env -f compose.yaml config
docker compose --env-file .env -f compose.yaml pull
docker compose --env-file .env -f compose.yaml up -d
docker compose --env-file .env -f compose.yaml ps
```

The PostgreSQL service is reachable only on the private Compose database network. The backend joins that network and the existing shared network; the frontend joins only the shared network. No service publishes a host port.

The images are published to GitHub Container Registry by the workflow after changes are merged to `main`. If the packages are private, authenticate the NAS Docker client to `ghcr.io` with a GitHub token that has `read:packages` permission before pulling.

### Important deployment boundary

This Compose project does not change the existing Nginx configuration, Cloudflare Tunnel routes, PoetryStream, or WorkDone. Public routing must be prepared as a separate, reviewed step. In particular, the existing WorkDone Discord interaction endpoint must remain reachable when its hostname is reused for the Poetry App frontend.

Do not run `docker compose down -v` on this project; the PostgreSQL volume contains persistent application data.


### Stage 5: import one local MP4 from QNAP

The running backend uses two additional bind mounts:
- `./incoming:/data/incoming:ro` — source files, never modified by the importer.
- `./media:/data/media:rw` — persistent imported files (outside images and Git).

The backend image runs as UID 100 / GID 101. Check host permissions and QNAP ACLs
before deployment. Do not change directory ownership recursively. Initially, the
configurable per-file safety limit is 2 GiB (`MEDIA_MAX_FILE_SIZE_BYTES`).
The import copies in 64 KiB chunks, not into heap memory.

After merging this stage, pulling published images, and reviewing the Compose diff:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml config --quiet
docker compose --env-file .env -f compose.yaml pull
docker compose --env-file .env -f compose.yaml up -d
docker compose --env-file .env -f compose.yaml run --rm --no-deps poetryapp-backend \
  --spring.main.web-application-type=none \
  "--app.import.filename=Bialoszewski Sen Peszek.mp4" \
  "--app.import.title=Białoszewski - Sen Peszek"
```

The database must already be running and healthy. The command adds a published
catalog entry and copies the source MP4 into `media`, using a random storage key;
it never deletes the original `incoming` file. Check the result using
`GET /api/v1/media`. SHA-256 uniqueness keeps retries idempotent. Only files
with an MP4 `ftyp` header are accepted in this stage; the actual codecs and
playback are validated in the streaming stage, not assumed by the importer.

**Boundaries:** there is no public import endpoint, no video playback/Range
endpoint yet, no media directory exposed by Nginx, and no automatic scanning.
Do not run the command until the PR has passed CI, been merged, and the new
backend image has been published and deployed. Do not use `docker compose down -v`.

### Stage 6: MP4 streaming with HTTP Range

The backend serves **published local MP4** files from the existing `media`
mount via `GET /api/v1/media/{id}/stream`. Files remain outside Docker
images and Git; the public API never exposes a storage key or file path.
Only records marked `PUBLISHED` with `LOCAL_FILE` and `VIDEO` can stream.
Unknown/unpublished records, unavailable files, and invalid storage keys
return 404.

Spring MVC's built-in Resource handling supports HTTP byte-range requests.
The endpoint uses a `FileSystemResource`, not an `InputStreamResource`, so a
video player can seek without copying the entire file into Java heap memory.
The frontend player will be connected in the next, separate stage.

After reviewing and merging this stage, let GitHub Actions publish the backend
image; then update **only the Poetry App backend** on QNAP:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-backend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-backend
```

Once the backend is ready, verify the imported video's byte ranges through
the existing public domain (without downloading the whole 572 MB):

```sh
curl -sS -o /dev/null -D - \
  -H 'Range: bytes=0-1023' \
  https://workdone.qzz.io/api/v1/media/576a370b-2fb0-4ade-8e80-9d99a1fa5313/stream
```

Expected: `206 Partial Content`, `Content-Range: bytes 0-1023/TOTAL`,
`Content-Type: video/mp4` and `Accept-Ranges: bytes`. Also test a
request near the end of the file and an unknown UUID (404).

No new mounts, Nginx configuration, Cloudflare Tunnel, database migrations,
or frontend changes are needed in this stage. Nginx continues to reverse-proxy
`/api/` to `poetryapp-backend` and retains the WorkDone Discord endpoint
exception. Avoid manually modifying file permissions.


### Stage 7: play the first imported MP4 in the existing home screen

The `Wiersz na dziś` card keeps its original cover and layout. It fetches the
published catalog from `GET /api/v1/media?size=100` and selects the known,
actually imported local-video title `Białoszewski - Sen Peszek`. The Play
button stays disabled if this item cannot be found or the API request fails.
No media UUID, storage key, filesystem path, or media file is compiled into the
frontend image. The featured artwork is replaced with a native HTML5 video
element only when the user presses Play. A close button returns to the same
cover. Native controls provide play/pause, seek, volume and fullscreen when
supported by the browser.

Video source: `/api/v1/media/{id}/stream`, same origin as the existing catalog,
using the Stage 6 HTTP Range backend. The browser requests byte ranges; no
JavaScript blob download, transcoding, or extra media service is introduced.

After merging and a successful GHCR publish, update **only the Poetry App
frontend** on QNAP:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

Then open `https://workdone.qzz.io/` in a normal browser:
1. The existing home layout and section order must stay unchanged.
2. The first card must show `GOTOWE DO ODTWORZENIA` and an enabled Play button.
3. Press Play: the actual imported film should play with native controls.
4. Seek to a later position and verify playback continues.
5. Close the player: the original cover returns.
6. Reload the page and verify playback is not automatically started.

If the browser reports a playback failure, inspect its Network tab for the
`/api/v1/media/{id}/stream` request, including status code and response
headers. The previous Stage 6 server-side test confirmed
`206 Partial Content` over Cloudflare for this film, but client codec and
seek behavior still need a browser test.

No changes to Compose, Nginx, Cloudflare Tunnel, PostgreSQL, or WorkDone are
part of Stage 7. Future catalog/search, audio, favorites and transcript
features remain separate stages.


### Stage 8: Browse the published media library

The existing bottom navigation now opens the **Biblioteka** view. Its list is
loaded from the existing, read-only `GET /api/v1/media?page=N&size=20`
endpoint. It displays only real published items returned by the API, without
seed content or filesystem paths. The page provides previous/next pagination,
a clear empty state, and retry when the API is unavailable.

A published `VIDEO / LOCAL_FILE` item can play directly in the library using
the existing `/api/v1/media/{id}/stream` endpoint and native HTML5 controls.
Switching items or leaving the library unmounts the previous video, stopping
playback. Other source types are listed without a misleading Play button until
their playback support has been implemented.

The **Wiersz na dziś**, **Poeci**, **Artyści** and **Wybrane dla Ciebie**
home-screen sections and their layout remain unchanged. Search, favorites,
audio import/streaming, and YouTube playback are not enabled in this stage.

After CI success, merge the PR, confirm the GHCR frontend publish is successful,
then update *only* the Poetry App frontend:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

Manually verify on `https://workdone.qzz.io/`:
1. The home screen and featured MP4 still play as before.
2. Tap **Biblioteka** to see the actual published film.
3. Play and seek in the library; close the player.
4. Return to **Ekran główny**; its layout remains unchanged.
5. The navigation buttons for unimplemented features stay disabled.
6. When more than 20 items exist, next/previous should page through them;
   with one item both pagination controls stay disabled.

Only the frontend and README change. No new backend, database, Nginx,
Cloudflare Tunnel, Compose, or Docker mount configuration is required.


### Stage 9: Import and play local MP3 audio

The existing one-off importer now accepts **MP3** files in addition to MP4.
It identifies the format by the source extension and performs a lightweight
MP3/MPEG Layer III frame-header check, including files beginning with an
ID3v2 tag. It still validates paths and file limits, copies in small chunks,
calculates SHA-256, prevents duplicate records, and preserves the original
file in read-only `incoming`. New MP3 objects use UUID storage keys with
`.mp3`, `AUDIO / LOCAL_FILE`, and `audio/mpeg` metadata.

The existing `GET /api/v1/media/{id}/stream` route supports published
local MP3 files with `Content-Type: audio/mpeg` and byte ranges. Existing
MP4 behavior stays unchanged. The frontend library now shows an audio Play
button and native HTML5 audio controls; it does not fabricate artists,
poets, titles or transcripts.

**Do not import automatically.** First inspect the real MP3 files on QNAP,
verify the desired title and recording metadata, and
then manually launch a one-off import. Provide the chosen file and display
title as shell variables:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp

# Set these variables to the confirmed exact filename and display title.
MP3_FILENAME='exact-filename.mp3'
DISPLAY_TITLE='Confirmed recording title'

docker compose --env-file .env -f compose.yaml run --rm --no-deps poetryapp-backend \
  --spring.main.web-application-type=none \
  "--app.import.filename=$MP3_FILENAME" \
  "--app.import.title=$DISPLAY_TITLE"
```

The above values are illustrative and **must be replaced** after checking the
source content; no automatic naming or bulk import is implemented.

Deploy in this order after CI, merge and successful GHCR image publishing:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-backend poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-backend poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

Once both services are ready, import one confirmed MP3 and check
`GET /api/v1/media`. For the returned audio ID, test a small HTTP range
request instead of fetching the full MP3:

```sh
curl -sS -o /dev/null -D - -H 'Range: bytes=0-1023' \
  "https://workdone.qzz.io/api/v1/media/ACTUAL_AUDIO_UUID/stream"
```

Expected: `206 Partial Content`, `Content-Type: audio/mpeg`,
`Accept-Ranges: bytes`. Finally verify audio play, pause, seeking and
switching between audio and existing video in the **Biblioteka** tab. Recheck
the home-screen MP4 player.

The initial MP3 validation is not a full audio decoder. Files with
unusual tag padding or unsupported frame headers may require inspection
rather than forced import. WAV, YouTube and automatic folder scanning are
not included. No new migrations, mounts, services or routing changes are
required; do not change QNAP permissions or use `docker compose down -v`.


### Stage 10: First verified poet and work detail pages (frontend only)

The home-screen section order stays unchanged. The existing **Poeci** section
now links to an editorial page for Miron Białoszewski:

- `/poeci/miron-bialoszewski` — short original biography, context, bibliography and works;
- `/utwory/odczepic-sie` — confirmed track 2, displayed in the API as `02 Track 02`;
- `/utwory/siodma-osma` — confirmed track 12, displayed as `12 Track 12`.

These two identifications were checked against the 75-track listing of
`Białoszewski do słuchu, vol. 3 — Blok` and confirmed by the owner after
listening. The profile and literary descriptions are original summaries
based on Culture.pl and Zintegrowana Platforma Edukacyjna (ZPE).
Each editorial page includes clickable source links and a clear statement
that the recording's performer has not been independently verified.

The **Biblioteka** view links the two known catalog entries to their
respective work pages. Media IDs, storage keys, audio files, and creator
credits are not hardcoded. Exact title matching is confined to the two
confirmed legacy catalog titles; persistent author/creator-to-media
relationships and editing tools remain a separate stage. No invented
transcripts, photos, biographies or recording performers are introduced.

The existing frontend Nginx config already supports SPA deep links via
`try_files $uri $uri/ /index.html`. Navigation to
`/biblioteka`, the poet profile, and the two work pages is therefore
supported by direct URLs and browser refresh without changing shared Nginx
or Cloudflare routing.

After merging the combined PR and successful GHCR publication, update only
`poetryapp-frontend` via the existing documented Compose command.
Manually verify:
1. All four home-screen sections stay in their original order.
2. From **Poeci**, open Miron Białoszewski and both work pages.
3. Use the work descriptions' source links and return to the poet page.
4. From **Biblioteka**, open the corresponding work pages for tracks 02 and 12.
5. Refresh each nested URL directly; then use the browser Back button.
6. Audio/video playback still works in the library and on the home screen.
7. Non-identified recordings are not attributed to a poet or performer.

The separate future roadmap item for time-synchronized captions remains a
plan, not an implemented feature.

Only the frontend and README change in this stage; no database migration,
backend endpoint, Docker mount, Compose, shared Nginx or Cloudflare change.


### Stage 11: Library-only playback controls and verified catalog titles (historical)

**Historical snapshot:** This restriction was superseded by Stage 15,
which restored inline playback on the home screen. Do not treat this stage
as a description of the current user interface.

The **Wiersz na dziś** section keeps its existing cover and section order.
Its action now navigates to `/biblioteka` rather than starting video
playback on the home page. The **Biblioteka** view is the sole frontend
location for the local MP3/MP4 playback controls.

The native audio and video players use `controlsList="nodownload"` to
request removal of the browser-provided Download action. This is a UI
preference only: browser support is inconsistent, and users can still
retrieve public stream URLs or save streamed bytes. It is **not DRM**
and must not be described as copy protection. Existing HTTP Range
streaming remains available for seek support.

The confirmed volume-3 tracks should display these titles in the
PostgreSQL `media_item.title` column:

- previously `02 Track 02` → **`Odczepić się`** (track 2);
- previously `12 Track 12` → **`Siódma, ósma`** (track 12).

These identifications were confirmed against the track listing and by
the owner. Do not rename the underlying media files, storage keys,
SHA-256 hashes or media IDs. No database migration or public write
endpoint is necessary for editing two existing content records.

After successful CI, merge and GHCR publication, deploy **only
`poetryapp-frontend`** with the existing Compose commands. After the
frontend is updated, verify the current catalog IDs and old titles on
the real QNAP database, and make the two title updates in a reviewed,
transactional, manual `psql` session. Avoid embedding live database
identifiers into application code or reusable migrations.

The editorial work mapping temporarily recognizes both existing
catalog titles and the renamed titles, so work-page links remain
available during the deployment/rename transition. Other recordings
(including the unverified CD and the short track with a suggestive
filename) stay unchanged until their contents have been confirmed.

Manual checks:
1. On the home page, the featured card remains visible and clicking its
   library icon opens `/biblioteka` without starting playback.
2. The home page contains no audio or video player; playback starts
   only within `/biblioteka`.
3. In supported browsers, MP3 and MP4 players show no native Download
   action, while play/pause, seek, and volume still work.
4. After the title transaction, the library displays the two verified
   titles and the linked detail pages still open.
5. The existing MP4 and other MP3s remain playable; QNAP services and
   media files are unchanged.

Only frontend files and README change; no backend, Flyway, database
schema, Compose, shared Nginx or Cloudflare updates are part of this
stage.


### Stage 12: Persistent literary works and recording associations (backend)

This stage adds a **catalog structure**, not guessed content:

- `creator` remains the existing person entity (used for poets and artists);
- `literary_work` stores an individual work (stable slug, title, optional
  original editorial summary, author reference, explicit published flag);
- `work_recording` links works to media. The many-to-many relationship
  supports several readings of one poem and compilation recordings containing
  several works.

Flyway migration `V3__literary_works_and_recordings.sql` creates only
new tables and indexes. It **does not** touch existing `media_item` rows,
modify the audio/video files, change titles, or seed author/performer credits.

Read-only endpoints:

- `GET /api/v1/works?page=0&size=20` — paginated **published**
  works (max size 100), sorted by title;
- `GET /api/v1/works/{slug}` — one published work and its author,
  verified editorial summary, and **published** recording records only;
- unknown or unpublished works return 404. Recordings still marked
  `PROCESSING` or `ERROR` do not appear within a work.

No public write endpoints are provided. Works begin as unpublished, with
no automatically generated creator, author, text, or recording attribution.
The current front-end editorial pages and the Library continue working
independently of this new API until a later approved migration of their
verified content and links. The database starts with an empty
`literary_work` table after deployment.

**Deployment caution:** Flyway runs on backend startup, so before merging
check the SQL diff and ensure the QNAP PostgreSQL database has a backup.
After successful CI, merge and GHCR publication, deploy **only the
`poetryapp-backend`** (not PostgreSQL, Nginx, Cloudflare, or PoetryStream).
Confirm the existing `GET /api/v1/media` remains unchanged and
`GET /api/v1/works` returns a valid empty page. Do not delete volumes.

**Next data-population stage (separate review):** verify the live IDs and
new titles of the two confirmed Białoszewski audio tracks, then insert
one creator and two works and link them in a manual transaction.
Do not infer other tracks, biographies, performers or transcript texts
from their filenames. The two existing frontend pages should later
read these persisted records instead of hardcoded title matches.


### Stage 13: Verified catalog data population (manual, completed)

After the schema work in Stage 12, the first confirmed creator and two
Białoszewski literary works were entered and linked to verified catalog
recordings in PostgreSQL. This was a **reviewed manual data operation**, not
a seed migration or a public write API. Further attributions require
independent confirmation; see Stage 14 for the API-backed presentation.

### Stage 14: Read published poet and work pages from PostgreSQL via API

The first creator and two works have been verified and inserted manually in
the production database. The existing read-only endpoints provide their
published metadata and recording associations:

- `GET /api/v1/creators?role=POET` — published poet preview and profile data
  (the current creator endpoint selects poets with a verified POET credit);
- `GET /api/v1/works` — published works, authors, and recording UUIDs;
- `GET /api/v1/works/{slug}` — the work detail and published recordings.

The frontend now builds the **Poeci** home-screen preview and the author/work
detail pages from these APIs. The Biblioteka's **O utworze** links are based
on `recordings[].id`, **not media titles**. All endpoints are paginated;
the client retrieves every published page with a request size of 100.

The static `editorialContent.ts` contains only separately sourced context,
album-track description, bibliography, and historical years for the two
verified Białoszewski works/profile. It no longer assigns work/media
relationships or duplicates production titles and biographies. The displayed
recording list comes only from the published API data. No invented performer
credits, full poem texts, or new stream URLs are introduced.

**Current author URL limitation:** the creator API has no slug field. The
frontend derives an author path from the creator's display name (including
Polish letters). This preserves `/poeci/miron-bialoszewski` without hardcoded
UUIDs. For a larger multilingual catalog or author-name changes, persistent
slugs will require an explicit backend migration/review.

**Read failure handling:** detail pages show loading, 404 and API-error states
rather than showing stale/hardcoded metadata. The library remains playable if
loading work associations fails, with a retry action for the missing links.

Only frontend sources and README change. No Flyway migration, backend change,
media reimport, QNAP mount, Nginx or Cloudflare change is required.

After CI succeeds and the PR is merged, wait for a successful GHCR publish
and deploy **only Poetry App's frontend**:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

Manual verification:
1. Home screen sections retain their order; **Poeci** lists Miron Białoszewski
   from the API and links to `/poeci/miron-bialoszewski`.
2. The profile displays the biography from the creator API and two works from
   the published works API.
3. `/utwory/odczepic-sie` and `/utwory/siodma-osma` load the correct
   titles, author and linked MP3 recordings from the work detail API.
4. Each of the two MP3s in **Biblioteka** shows the correct **O utworze**
   link, while other recordings have no invented work association.
5. Audio/video playback remains available **only inside Biblioteka** and
   native download UI is hidden in supported browsers.
6. Reloading nested routes works; unknown work slugs return the in-app 404.
7. With a failed `/api/v1/works` request, the library still plays recordings.


### Stage 15: Restore playback on the home page and add YouTube support

The **Wiersz na dziś** home-screen card now plays the existing published
`Białoszewski - Sen Peszek` MP4 *in place*, with native pause, seek, volume
and close controls. It still identifies the real imported media by its catalog
title and takes the stream UUID from the API. Its native video element sets
`controlsList="nodownload"` (browser-dependent UI hiding only, not DRM).

The **Biblioteka** can now play published `VIDEO / YOUTUBE` catalog records
using the official YouTube iframe embed. It reads `sourceUrl` from
`GET /api/v1/media`, accepts only HTTPS links from known YouTube domains,
validates the 11-character video ID and transforms that ID into a
`youtube-nocookie.com/embed/` URL. The iframe is only mounted after clicking
Play. The library closes/unmounts the player when switching items. A link to
the original YouTube video is always available when the iframe is visible,
because the publisher may block third-party embeds. Existing local MP3/MP4
streaming and title-to-work UUID relationships remain unchanged.

On the home page, the existing **Wybrane dla Ciebie** section displays a
published YouTube catalog video (if available), with a Play button for an
in-page embed, keeping the existing home section order and visual system.
Until a YouTube record exists, it continues to show the original empty state.

The requested film is identified by external educational references as
**The Love Song of J. Alfred Prufrock**, by **T. S. Eliot**, read by
**Anthony Hopkins**, video ID `PLNsPhKlucY`. Check playback of the live YouTube embed in an actual browser.
Use the original publisher's video via iframe; never download or rehost it.
Supporting identification references:
- https://www.academia.edu/15331985/a_Spring_2015_Swarthmore_College_survey_course_in_Modern_American_Poetry_from_Whitman_and_Dickinson_to_the_present_
- https://teachingcollegelitcom.wordpress.com/teaching-tips-2/world-literature-youtube-enhanced/

The schema already supports `source_type='YOUTUBE'`, so **no new Flyway
migration or backend change is necessary**. After CI, merge and successful
GHCR publish, deploy **only the Poetry App frontend**. Afterwards use
a manual idempotent transaction to publish the YouTube catalog record:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1

docker compose --env-file .env -f compose.yaml \
  exec -T poetryapp-postgres \
  sh -c 'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
BEGIN;

DO $$
DECLARE
    existing_count integer;
BEGIN
    SELECT count(*) INTO existing_count
      FROM media_item
     WHERE source_type = 'YOUTUBE'
       AND source_url = 'https://www.youtube.com/watch?v=PLNsPhKlucY';

    IF existing_count > 1 THEN
        RAISE EXCEPTION 'Duplicated YouTube source URL in catalog';
    END IF;

    IF existing_count = 0 THEN
        INSERT INTO media_item (
            id, title, media_type, source_type, source_url,
            publication_status, transcript_status, published_at
        ) VALUES (
            gen_random_uuid(),
            'The Love Song of J. Alfred Prufrock — T. S. Eliot, Anthony Hopkins',
            'VIDEO', 'YOUTUBE',
            'https://www.youtube.com/watch?v=PLNsPhKlucY',
            'PUBLISHED', 'NOT_AVAILABLE', CURRENT_TIMESTAMP
        );
    END IF;
END
$$;

COMMIT;

SELECT id, title, source_type, source_url, publication_status
  FROM media_item
 WHERE source_type = 'YOUTUBE'
   AND source_url = 'https://www.youtube.com/watch?v=PLNsPhKlucY';
SQL
```

This writes metadata only. No local file, storage key, checksum, transcript,
creator link or recorded-media copy is created. Subsequent work can add the
verified Eliot/Hopkins credits and a `literary_work` entry, but these are
not inferred automatically from filenames or third-party content. The SQL
is safe to rerun for the same canonical URL and will not create duplicates.

After the SQL, validate `GET /api/v1/media?size=20` includes six items,
one with source type `YOUTUBE`. Confirm play/close from **Biblioteka** and
**Wybrane dla Ciebie**, and original MP4 play/close from **Wiersz na dziś**.
If YouTube has disabled embedding, the watch link must still open the source
video. Check that native local players have no Download button in supported
browsers; YouTube's own player UI is under YouTube's control.

No changes to PostgreSQL schema, backend image, Compose, shared Nginx,
Cloudflare or other QNAP services in this stage.


### Stage 16: Database-backed artists and credited recordings

The existing home **Artyści** section now fetches the real list of creators
credited as `ARTIST` through `GET /api/v1/creators?role=ARTIST`.
In Stage 16, artists used a simple creator row, matching **Poeci**,
with a profile link at `/artysci/{name-based-slug}`.
Stage 17 subsequently replaced both lists with horizontal cards.

To show an artist's actual recordings without guessing from their name or
the media title, the backend adds the read-only endpoint:

- `GET /api/v1/creators/{id}/media?role=ARTIST&page=0&size=20`

It filters `media_credit.credit_role = ARTIST` and
`media_item.publication_status = PUBLISHED`, is paginated (1–100 per page),
sorts newest publication first, and returns the existing `MediaItemResponse`
shape. Unknown creator UUIDs return 404; invalid/missing role and invalid
pagination return 400. The same endpoint supports `role=POET` for future
creator catalog work.

The artist detail page shows the returned credited recordings and, where
an existing published `literary_work` contains the corresponding media UUID,
a link to that literary work. It links to the Biblioteka for playback.
It does not invent biographies, portraits, titles, actor roles or transcripts.
For the first confirmed data, `Anthony Hopkins` should appear at
`/artysci/anthony-hopkins` with the previously linked T. S. Eliot YouTube
reading. Artist and recording identifiers come from the API, not hardcoded
into React.

Stage 16 did not yet introduce horizontal/swipeable tiles;
they were implemented in Stage 17. The existing
home section order, **Wiersz na dziś** MP4 playback, YouTube recommendations,
Biblioteka playback, and native `nodownload` UI settings remain unchanged.

**Deployment after CI, merge, and a successful GHCR publish:**
the backend must be updated **before** the frontend because the new profile
uses the newly added endpoint. No Flyway migrations or data writes:

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1

docker compose --env-file .env -f compose.yaml pull poetryapp-backend || exit 1
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-backend || exit 1
docker compose --env-file .env -f compose.yaml ps

# After backend startup:
curl -fsS "https://workdone.qzz.io/api/v1/creators?role=ARTIST"
curl -fsS "https://workdone.qzz.io/api/v1/creators/c1419f4f-6c15-4a7b-8005-049a84a14208/media?role=ARTIST"

docker compose --env-file .env -f compose.yaml pull poetryapp-frontend || exit 1
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend || exit 1
docker compose --env-file .env -f compose.yaml ps
```

Manual verification: the home **Artyści** section shows Anthony Hopkins
from API, `/artysci/anthony-hopkins` lists his published YouTube reading
and links to the T. S. Eliot work, while other authors and existing audio/video
players keep working. A creator without a credited published recording
must not show any unrelated media. Browser refresh on an artist URL should
load normally.

All changes remain inside Poetry App: no file import, database changes,
QNAP mounts, Nginx, Cloudflare, PoetryStream or WorkDone service changes.


### Stage 17: Swipeable catalog cards on the home page (frontend only)

The existing **Poeci**, **Artyści** and **Wybrane dla Ciebie** sections
now use one small, dependency-free `HorizontalCardRail` component:
- Horizontal scroll and touch swipe, with a preview of the next card on
  narrow screens and visible thin scrollbars when supported.
- Prev/next arrow buttons appear **only when content actually overflows**.
  Buttons disable at the beginning/end; a single card has no fake controls.
- The rail itself can receive keyboard focus. Arrow Left/Right scroll one
  card; Home/End go to the first/last card. Key handling is restricted to
  the focused rail so inputs, media players and nested links work normally.
- CSS scroll snapping keeps cards aligned without autoplay or automatic
  rotation. `prefers-reduced-motion` disables smooth scrolling.
- All cards use neutral text, icon and background treatment — no invented
  portraits, thumbnails, author biographies, or credits.
- Loading, empty and API failure states preserve the existing home layout.
  An API failure displays a retry action without stale or fake entries.
- The **Wiersz na dziś** featured MP4 remains a separate large card with
  in-place playback. The section order stays unchanged.

**Live data:** Poets are still fetched from
`GET /api/v1/creators?role=POET`, artists from
`GET /api/v1/creators?role=ARTIST` and link to their existing profiles.
Recommendation cards show the first 20 **published, playable** media
records from `GET /api/v1/media?page=0&size=20` in the catalog's
newest-first order. This is a bounded editorial-style catalog preview,
**not** an algorithmic personalized recommendation service. Invalid
or unsupported source types are not offered a misleading Play button.
A separate future stage can add curated selection or pagination.

The recommendations rail plays **one of its own cards at a time**:
- published local `AUDIO` -> existing MP3 streaming with native audio controls;
- published local `VIDEO` -> existing MP4 streaming with native video controls;
- validated `YOUTUBE` video -> the existing privacy-enhanced official
  YouTube iframe and a fallback link to the source.
Opening another recording unmounts the previous player. Closing the card
unmounts it without changing the URL or leaving the home screen.
Local players request `controlsList="nodownload"` (not DRM).
No media is copied, reimported, or stored in the database.

**Scope:** frontend only (React components, CSS and README). No new
dependencies, backend endpoints, Flyway migrations, database updates,
Nginx, Cloudflare, Compose, media volume or deployment changes.

**Deployment (only after merge + green GHCR publish):**

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend || exit 1
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend || exit 1
docker compose --env-file .env -f compose.yaml ps
```

**Manual browser acceptance checklist (mobile and desktop):**
1. Confirm the unchanged order: Wiersz na dziś, Poeci, Artyści,
   Wybrane dla Ciebie. Featured MP4 still plays, pauses and seeks.
2. On a 320–390 px phone, swipe Poeci / Artyści / recommendations sideways,
   verify a partial next card is visible where two or more items exist,
   and ensure the *whole page* does not scroll horizontally.
3. On desktop, try arrow controls on an overflowing rail; disabled arrows
   must not scroll past the ends. At wide widths where all cards fit,
   arrows disappear instead of implying more content.
4. Tab onto a rail itself, press Arrow Left/Right and Home/End; then tab
   into a card link or Play button. Native keyboard activation and
   player keyboard controls must still work.
5. At the Stage 17 acceptance test, the dataset had **two poets, one artist,
   six media items** (a historical snapshot, not a fixed catalog size):
   verify T. S. Eliot, Miron Białoszewski, Anthony Hopkins, and
   published YouTube, MP3, and MP4 cards with no fabricated associations.
6. Open a YouTube card and use the official iframe; close it and confirm
   playback stops. Open MP3/MP4 cards, play and seek, then switch to
   another recording and confirm the previous player unmounts.
7. Test browser zoom (200%), narrow display and `prefers-reduced-motion`;
   focus rings and text labels must remain visible, without overlapping
   player buttons or navigation.
8. Simulate an API failure in the browser Network tab, verify a clear
   error/retry state. A singleton/empty section must not expose
   non-functional arrows. Confirm the standalone Biblioteka still works.

The CI production build checks TypeScript and Vite bundling. Real
touch/keyboard playback behavior must still be confirmed after deployment
on target browsers; CI alone does not prove it.


### Stage 18: Search the published catalog (frontend only)

The bottom-navigation **Szukaj** (magnifying glass) now links to `/szukaj`.
The search page loads the **published** catalog using the existing,
read-only, paginated endpoints:

- `GET /api/v1/media` — recording titles and playback metadata;
- `GET /api/v1/works` — published literary works with confirmed authors;
- `GET /api/v1/creators?role=POET` — poets;
- `GET /api/v1/creators?role=ARTIST` — artists.

The frontend fetches all pages (100 records per page, as existing
`catalogApi.ts` already does for authors and works) and filters the
loaded metadata locally as the user types. This is suitable for the small
MVP catalog; it is **not** a server-side full-text search index and
does not search unverified transcripts or the contents of MP3/MP4 files.
Matching is case-insensitive, ignores Polish diacritics and punctuation,
and requires every entered word to be present in the searchable title
and/or confirmed author name. Empty input does not display fake results.

Results are grouped as **Nagrania**, **Utwory**, **Poeci** and **Artyści**.
Person and work results link to existing API-backed detail pages.
Published MP3 and MP4 recordings use the existing HTTP Range stream
and native player; verified YouTube links use the existing official
privacy-enhanced iframe with a watch-link fallback. Only one player on
the Search page is active at once. Changing or clearing the query,
switching media, or leaving the page unmounts the player. Local players
use `controlsList="nodownload"` as a browser UI hint, not DRM.

Loading, API failure/retry, empty-query, and no-results states are
explicit. No new search backend, library, schema migration, import,
credentials or QNAP infrastructure is added. The original home layout
and three stage-17 horizontal rails remain unchanged. The **Ulubione**
and **Edukacja** buttons remain intentionally outside this stage.

**Deployment after PR review, green CI, merge and GHCR publish:**

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

**Manual smoke tests before presenting the MVP:**

1. Tap **Szukaj** on a phone. Its active navigation state is visible;
   refreshing `/szukaj` opens the same search page.
2. Search `Białoszewski`, `Hopkins`, `Eliot`, and `osma` (without
   accents); only actual published catalog matches should appear.
   Terms in a different order should still match, and clearing the
   query should return to the entry prompt.
3. Open a poet, artist and work result; the correct existing profile
   should appear and direct URL reload must work.
4. Play one MP3, one MP4 and one YouTube video from search (when
   present); seek local media, switch results and close the player.
   Check the official YouTube source link if the embed is blocked.
5. Try a nonsense query, an empty catalog, API outage/retry, keyboard
   navigation, 320px phone width and 200% browser zoom.
6. Revisit the original home rails, Wiersz na dziś, Biblioteka, and
   artist/poet pages. Check there are no regressions.

Before an external demo, verify the media links and public domain/route.


---

## Etap 19 — feedback: katalog PoetryStream i strona nagrania z tekstem (wdrożony 24.11.2026)

Zakres wdrożony w gałęzi `feature/poetrystream-synced-reading`:

1. **Import demonstracyjnego katalogu PoetryStream** z wersjonowanego pliku
   `poetry-stream/backend/src/main/resources/db/migration/V2__demo_data.sql`.
   Migracja `V5__import_poetrystream_demo_catalog.sql` uruchamia się **tylko
   w profilu `prod`**. Dodaje 6 utworów i powiązanych poetów; 5 utworów ma
   nagrania MP3 na archive.org, transkrypcje z 254 wersami, wykonawców
   i relacje utwór–nagranie. Szósty utwór (T. S. Eliot) jest bez nagrania,
   ponieważ w demonstracyjnych danych źródła znajduje się nieprawidłowy
   identyfikator YouTube. **To import danych z repozytorium, a nie odczyt
   bieżącej produkcyjnej bazy PoetryStream.** Biografie zastępcze i losowe
   zdjęcia z PoetryStream nie są importowane.
2. **Odtwarzanie źródeł**: `EXTERNAL_AUDIO` dopuszcza wyłącznie
   zweryfikowaną składniowo lokalizację HTTPS w domenie `archive.org`
   (lub jej subdomenie) wskazującą na MP3. Strumień idzie bezpośrednio
   z archive.org; nic nie jest kopiowane do QNAP ani bazy. Istniejące
   nagrania lokalne i YouTube działają jak dotychczas. Przed pokazem
   sprawdzić dostępność źródeł i działanie linków.
3. **API tekstów**: `GET /api/v1/media/{uuid}/transcript` zwraca
   język, status weryfikacji, tekst, `startOffsetMs`, posortowane wersy
   oraz opcjonalne `startMs` / `endMs`. Endpoint nie udostępnia tekstów
   nieopublikowanych nagrań; brak transkrypcji zwraca 404.
4. **Strona nagrania**: `/nagrania/{uuid}` obsługuje MP3, MP4 i
   zatwierdzony format URL YouTube, przełącznik „Włącz/Wyłącz napisy”,
   przewijany tekst z podświetleniem aktualnego wersu i synchronizację
   z pauzą oraz przewijaniem nagrania. Dla kompletnego zbioru znaczników
   `startMs/endMs` dopasowanie odbywa się do czasu odtwarzania.
   Dla starych danych z PoetryStream wiersze nie mają czasów i są
   przybliżane proporcjonalnie do czasu odtwarzania od `startOffsetMs`.
   UI zawsze oznacza taki wynik „**synchronizacją orientacyjną**”.
   Kiedy przeglądarka nie podaje długości nagrania, nie udajemy synchronizacji.
   YouTube iframe nie wystawia tu bieżącego czasu — brak obietnicy napisów
   zsynchronizowanych dla takich nagrań.
5. **„Wybrane dla Ciebie”**: kafelki nie zawierają już odtwarzacza.
   Każdy otwiera stronę nagrania. Pozostałe ścieżki Biblioteki i Szukaj
   zachowują odtwarzanie, a dodatkowo prowadzą do nowej podstrony.
   Profil utworu odsyła bezpośrednio do odtwarzania z napisami.

**Działania redakcyjne przed zaakceptowaniem dokładnej synchronizacji:**
sprawdzić pełne teksty i odsłuchać każde z pięciu źródeł,
uzupełnić zweryfikowane czasy `start_ms` i `end_ms` dla wszystkich wersów
oraz po weryfikacji oznaczyć transkrypcję `VERIFIED`.
Nie stosować automatycznego statusu `VERIFIED` dla orientacyjnego importu.

**Wdrożenie po zielonym CI, review i scaleniu PR:**

```sh
# Najpierw kopia zapasowa PostgreSQL; migracja V5 zapisuje rekordy.
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
docker compose --env-file .env -f compose.yaml pull poetryapp-backend poetryapp-frontend
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-backend poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
curl -fsS https://workdone.qzz.io/api/v1/works?size=20
```

Sprawdzić `/nagrania/{uuid}` dla lokalnego MP3, MP4, zewnętrznego MP3 i
YouTube, przełącznik napisów, zmianę pozycji, pauzę, ekran telefonu,
brak transkrypcji i błędne/nieosiągalne źródło. Zweryfikować, że kafelki
nie odtwarzają w miejscu. Dopiero po wdrożeniu i testach oznaczyć ten
etap jako działający produkcyjnie.

### Etap 24 (zaplanowany) — polski i angielski interfejs

Zakres przeniesiono do [roadmapy](ROADMAP.md#etap-24--interfejs-plen).

### Etap 25 (zaplanowany) — panel administracyjny

Zakres przeniesiono do [roadmapy](ROADMAP.md#etap-25--cms-i-proces-publikacji).

---

## Etapy 19.1–19.4 — drugi feedback (wdrożone na QNAP według potwierdzenia właściciela)

- **19.1 Ulubione:** działający przycisk i osobna strona z informacją o wersji MVP; bez pozorowanego zapisywania.
- **19.2 Edukacja:** Najmłodsi (bez granic wieku), I–III, IV–VI, VII–VIII, liceum/technikum i Warte poznania. Rozwijane listy odróżniają propozycje od wymagań podstawy z 2024 r.; nowe zasady MEN obowiązują stopniowo od września 2026 r. od klas I i IV. To wybór poezji, nie pełna lista obowiązkowa dla każdego rocznika. Link do nagrania pojawia się tylko przy zgodnym opublikowanym utworze i autorze z API.
- **19.3 YouTube:** oficjalny widoczny IFrame Player API, odczyt czasu co 250 ms, obsługa pauzy i przewijania przez zegar odtwarzacza. Bez pobierania, wydzielania audio, ukrywania filmu czy dodatkowego obciążania QNAP transkodowaniem. W razie blokady API tekst można czytać ręcznie, a link do YouTube pozostaje dostępny.
- **19.4 Napisy PL/EN:** flagi Polski i Wielkiej Brytanii, dostępne nazwy dla czytników ekranu, brakujący język nieaktywny. Wybór nie przeładowuje nagrania; UI pozostaje polskie. Własne audio, wideo i YouTube korzystają z tego samego mechanizmu.

### Baza i API

Migracja V6 zachowuje wszystkie dotychczasowe identyfikatory, teksty, segmenty,
czasy i statusy, a zmienia relację na wiele ścieżek dla jednego nagrania.
`transcript`: unikatowe `(media_item_id, language_code)`, `full_text`,
`translator_name`, `verification_status`, `public_visible`, `start_offset_ms`.
`transcript_segment`: kolejność wersów i niezależne `start_ms/end_ms` dla każdej ścieżki.
Stary nieustalony język zachowujemy jako `und`; nie przypisujemy go fałszywie do flagi.
Dotychczasowy `media_item.transcript_status` jest polem historycznym;
status każdej ścieżki jest teraz źródłem prawdy. Istniejące ścieżki zachowują widoczność.
Nowe ścieżki wprowadzane SQL domyślnie są prywatne (`public_visible=false`);
status weryfikacji tekstu i jego widoczność są niezależnymi polami.

- `GET /api/v1/media/{uuid}/transcripts` — lista publicznych ścieżek (pusta lista, gdy brak), 404 dla nieopublikowanego/nieznanego nagrania.
- Dotychczasowy `GET /api/v1/media/{uuid}/transcript` pozostaje kompatybilny (PL, następnie EN, następnie inny dostępny język; 404 dla braku).
- Brak publicznego zapisu i edytora. Docelowo panel administratora edytuje te rekordy i czasy.

Przekład Eliota przez Mariana Polaka-Chlabicza (Tekstualia 2/2024) wprowadzić
jako ścieżkę PL ze statusem DRAFT i `public_visible=false`, po wskazaniu
właściwego UUID nagrania. Dla ścieżki EN sprawdzić źródło i zgodność tekstu
z nagraniem. Czasy obu wersji wymagają odsłuchu; bez kompletnych czasów
nie oznaczać ich jako VERIFIED. Brakujące audio można uzupełnić plikiem MP3.

### Wdrożenie i odbiór

Po zielonym CI, scaleniu i publikacji GHCR wykonać kopię PostgreSQL przed V6,
pobrać backend i frontend oraz uruchomić oba, jak dla etapu 19.
Sprawdzić migrację V6, zachowanie 254 wcześniejszych segmentów, endpoint
`/transcripts`, oba przyciski na telefonie, odświeżenie podstron, edukacyjne
odnośniki, oba języki na testowym nagraniu (zmiana bez utraty pozycji),
blokadę prywatnej ścieżki, brak danych, pauzę i przewijanie YouTube/MP3/MP4.
Nie zmieniać Compose, Nginx, Cloudflare ani plików medialnych.


## Etap 19.5 — czytelniejsza Edukacja (frontend)

Status: scalony z `main` w PR #22; CI i publikacja obrazu zakończone sukcesem. Odbiór wdrożenia na QNAP do potwierdzenia.

Redesign na podstawie zaakceptowanej makiety: ciepłe tło, oliwkowe akcenty,
większy tytuł szeryfowy, obramowana informacja o podstawie programowej i
linki źródłowe z ikonami. Sześć dotychczasowych kategorii pozostaje w tej samej
kolejności. Natywne `details/summary` zachowują obsługę klawiatury; otwarty
nagłówek ma wyróżnione tło i obrócony chevron. Grupy wymagań i propozycji
mają własne nagłówki, a wiersze czytelne tytuły i nazwiska autorów.
Dla powtarzających się pozycji „Wybrane wiersze/teksty” nazwisko jest pierwsze.

Przyciski „Słuchaj” / „O utworze” pojawiają się tylko dla istniejącego
dopasowania z API. Pozycje informacyjne nie udają aktywnych linków.
Nie zmieniono programu edukacyjnego, treści katalogu ani logiki odtwarzania.
Wzmocniono również kontrast i aktywny stan wspólnej nawigacji.
Układ przewiduje szerokości od 320 px, długie nazwiska, zawijanie linków
i obszary dotyku o wysokości co najmniej 44 px dla działań na stronie Edukacja.
Nie dodano bibliotek, fontów zewnętrznych, obrazów ani infrastruktury.

### Wdrożenie po zielonym CI, merge i publikacji GHCR

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
docker compose --env-file .env -f compose.yaml pull poetryapp-frontend || exit 1
docker compose --env-file .env -f compose.yaml up -d --no-deps poetryapp-frontend
docker compose --env-file .env -f compose.yaml ps
```

### Odbiór w przeglądarce

1. Otwórz https://workdone.qzz.io/edukacja na telefonie (320–390 px)
   i komputerze; sprawdź czytelność bez poziomego przewijania.
2. Rozwiń IV–VI, porównaj układ z makietą, sprawdź pozostałe kategorie,
   długie tytuły i autorów, zoom 200% oraz Tab/Enter/Spację.
3. Otwórz „Słuchaj” przy dostępnym nagraniu (np. Pani Twardowska),
   wróć do Edukacji; sprawdź, że niedostępne pozycje nie mają fałszywych linków.
4. Odśwież podstronę, sprawdź linki źródłowe oraz pięć zakładek nawigacji.
   Przy błędzie API lista edukacyjna pozostaje czytelna.
5. Sprawdź ekran główny, Bibliotekę i odtwarzacz z napisami PL/EN.
   Nie zmieniamy bazy, plików medialnych, napisów, Nginx ani Cloudflare.

Build CI nie zastępuje wizualnego testu na realnym telefonie. Nie oznaczać
etapu jako wdrożonego bez potwierdzenia na QNAP.
