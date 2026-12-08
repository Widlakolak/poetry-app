# Poetry App

### Cyfrowa przestrzeń do słuchania, czytania i odkrywania poezji

Poetry App to aplikacja internetowa poświęcona poezji, łącząca interpretacje aktorskie, nagrania audio i wideo, teksty literackie oraz ich tłumaczenia.

Projekt powstał z myślą o popularyzacji poezji, ułatwieniu dostępu do literatury oraz wspieraniu edukacji literackiej. Aplikacja umożliwia poznawanie utworów poprzez ich interpretacje, odkrywanie poetów i wykonawców oraz śledzenie tekstu podczas odtwarzania nagrania.

**Demo** [workdone.qzz.io](https://workdone.qzz.io/)

## Status projektu

Demonstracyjna wersja MVP działa na QNAP i jest dostępna w przeglądarce na komputerze i telefonie. Architektura umożliwia stopniową rozbudowę katalogu, odtwarzacza i sekcji Edukacja.

## Funkcjonalności

### Strona główna

- **Wiersz na dziś** - stała, wyróżniona interpretacja wideo z odtwarzaniem na stronie głównej.
- **Poeci** i **Artyści** - poziomo przewijane kafle prowadzące do profili twórców.
- **Wybrane dla Ciebie** - kafle z najnowszymi dostępnymi nagraniami, wybieranymi według kolejności publikacji.
- Responsywny układ z nawigacją dostosowaną do komputera i telefonu.

### Biblioteka i katalog

- Przeglądanie opublikowanych nagrań w Bibliotece.
- Profile poetów i wykonawców z powiązanymi utworami lub nagraniami. Portret i biogram pojawiają się, gdy są dostępne.
- Strony utworów z dostępnymi opisami i interpretacjami.
- Wyszukiwanie w metadanych katalogu po tytułach i nazwiskach, również bez polskich znaków.
- Bezpośrednie przejścia między powiązanymi pozycjami. Adresy nagrań używają slugów, a wcześniejsze linki z UUID prowadzą do odpowiednich stron.
- Zakładka **Ulubione** zawiera informację o planowanym zapisywaniu utworów.

### Odtwarzacz multimedialny

- Lokalne pliki MP3 i MP4 z obsługą HTTP Range.
- Zewnętrzne MP3 z archive.org oraz osadzone filmy YouTube z linkiem do źródła.
- Pauza, wznowienie i przewijanie nagrań.

### Teksty i tłumaczenia

- Wyświetlanie tekstu podczas odtwarzania i przełączanie dostępnych ścieżek PL/EN bez przerywania nagrania.
- Włączanie i wyłączanie tekstu, podświetlanie bieżącego wersu i automatyczne przewijanie.
- Obsługa zapisanych znaczników początku i końca, gdy są dostępne dla wszystkich segmentów. Dla ścieżek bez kompletu znaczników pozycja w tekście jest wyznaczana orientacyjnie według czasu odtwarzania i długości nagrania. Interfejs oznacza ten tryb jako „Synchronizacja orientacyjna”.
- Informacje o tłumaczach, jeśli podano je w katalogu.

### Edukacja

- Sześć kategorii z propozycjami lektur, z podziałem na poziomy edukacji i sekcją **Warte poznania**.
- Odnośniki do stron utworów i interpretacji dostępnych w katalogu.

## Technologie

| Warstwa | Technologie |
| --- | --- |
| Backend | Java 21, Spring Boot 4.0.2 |
| Frontend | React 18, TypeScript, Vite |
| Baza danych | PostgreSQL 17 na QNAP, H2 lokalnie i w testach backendu |
| Dostęp do danych | Spring Data JPA, Hibernate |
| Migracje | Flyway |
| Budowanie | Gradle Wrapper 9.3.0, Kotlin DSL, npm |
| Testy | JUnit, Spring Boot Test, Playwright |
| Konteneryzacja | Docker, Docker Compose |
| Serwer HTTP i reverse proxy | Nginx |
| Infrastruktura | QNAP, Cloudflare Tunnel |
| CI i publikacja obrazów | GitHub Actions, GitHub Container Registry |
| Diagnostyka backendu | Spring Boot Actuator |

## Architektura

Backend jest modularnym monolitem udostępniającym REST API katalogu. Frontend to aplikacja SPA odpowiedzialna za prezentację treści, nawigację, odtwarzanie multimediów i obsługę napisów.

```text
                      Internet
                          |
                  Cloudflare Tunnel
                          |
                 Nginx (reverse proxy)
                          |
              +-----------+-----------+
              |                       |
        Nginx + React           Spring Boot
          Frontend                REST API
                                      |
                            +---------+---------+
                            |                   |
                       PostgreSQL        Pliki nagrań
                                         i portretów
```

PostgreSQL przechowuje metadane katalogu, powiązania między twórcami, utworami i nagraniami, teksty, tłumaczenia oraz znaczniki czasu. Lokalne pliki multimedialne i portrety są przechowywane w systemie plików poza bazą i obrazami Docker.

## Model danych

| Encja | Dane |
| --- | --- |
| `Creator` | Poeta lub wykonawca |
| `LiteraryWork` | Utwór literacki i jego autor |
| `MediaItem` | Nagranie audio lub wideo, źródło i status publikacji |
| `MediaCredit` | Powiązanie nagrania z twórcą wraz z rolą |
| `Transcript` | Ścieżka tekstowa w danym języku przypisana do nagrania |
| `TranscriptSegment` | Uporządkowany fragment ścieżki z opcjonalnymi znacznikami czasu |

`LiteraryWork` i `MediaItem` łączy relacja wiele do wielu przez tabelę `work_recording`. Nagranie może mieć wielu twórców oraz po jednej ścieżce tekstowej dla każdego języka.

## REST API

| Metoda | Endpoint | Opis |
| --- | --- | --- |
| GET | `/api/v1/media` | Katalog opublikowanych nagrań |
| GET | `/api/v1/media/{id}` | Nagranie według UUID |
| GET | `/api/v1/media/by-slug/{slug}` | Nagranie według sluga |
| GET | `/api/v1/media/{id}/relations` | Powiązani twórcy i utwory |
| GET | `/api/v1/media/{id}/stream` | Strumień lokalnego MP3 lub MP4 z obsługą HTTP Range |
| GET | `/api/v1/media/{id}/transcripts` | Publiczne ścieżki tekstowe opublikowanego nagrania |
| GET | `/api/v1/creators` | Katalog twórców z opcjonalnym filtrem `role=POET` lub `role=ARTIST` |
| GET | `/api/v1/works` | Katalog opublikowanych utworów |
| GET | `/api/v1/works/{slug}` | Utwór z powiązanymi nagraniami |
| GET | `/actuator/health` | Stan backendu, sprawdzany na QNAP wewnątrz kontenera |

Publiczne API katalogu służy do odczytu. Status publikacji nagrania, widoczność ścieżki i status weryfikacji tekstu są niezależne. [Dokumentacja backendu](backend/README.md)

## Import i zarządzanie danymi

Nagrania, portrety i ścieżki tekstowe wprowadza się poleceniami uruchamianymi z backendem w trybie konsolowym. Import katalogu, portretów i ścieżek tekstowych ma tryb podglądu zmian. Sumy SHA-256 służą do sprawdzania plików i rozpoznawania powtórnych importów nagrań. Importer ścieżek sprawdza sumy kontrolne plików i zgłasza brak zmian, jeśli tekst i dane tłumacza są identyczne.

Nowe ścieżki z importera tekstów pozostają prywatne ze statusem `DRAFT`. Publikację i archiwizację wykonuje się według procedur dla poszczególnych materiałów. Panel administracyjny jest w planie dalszego rozwoju.

## Struktura repozytorium

```text
poetry-app/
|-- backend/
|   |-- src/main/
|   |-- src/test/
|   |-- build.gradle.kts
|   |-- gradlew
|   `-- Dockerfile
|-- frontend/
|   |-- src/
|   |-- tests/
|   |-- package.json
|   `-- Dockerfile
|-- docs/
|-- .github/workflows/
|-- compose.yaml
|-- .env.example
|-- ROADMAP.md
`-- README.md
```

## Uruchomienie lokalne

Do uruchomienia deweloperskiego potrzebne są JDK 21, Node.js 22 i npm. Docker i Docker Compose służą do pracy z obrazami i konfiguracją wdrożeniową.

### Backend

W pierwszym terminalu, z katalogu głównego repozytorium, uruchomić backend.

```sh
cd backend
./gradlew bootRun
```

Domyślnie backend nasłuchuje na porcie `8080`. Flyway tworzy schemat w bazie H2 w pamięci, bez przykładowych danych katalogu.

Do uruchomienia z własnym PostgreSQL 17 ustawić `SPRING_PROFILES_ACTIVE=prod` oraz zmienne `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` i `CORS_ALLOWED_ORIGINS`. `DB_URL` ma format JDBC, np. `jdbc:postgresql://localhost:5432/poetryapp`. Flyway stosuje w tym profilu także migrację V5 z wersjonowanymi danymi demonstracyjnymi.

### Frontend

W drugim terminalu, również z katalogu głównego repozytorium, zainstalować zależności i uruchomić Vite z przekazywaniem `/api` do backendu.

```sh
cd frontend
npm install --no-package-lock
node --input-type=module <<'JS'
import { createServer } from 'vite';

const server = await createServer({
  server: { proxy: { '/api': 'http://127.0.0.1:8080' } },
});
await server.listen();
server.printUrls();
JS
```

Aplikacja otwiera się pod adresem podanym przez Vite, domyślnie `http://localhost:5173`. Pliki multimedialne używane w publicznej demonstracji są przechowywane na QNAP. Uruchomienie lokalne nie pobiera tych plików.

## Testy

Testy backendu obejmują katalog, import, publikację, napisy i strumieniowanie. Playwright sprawdza nawigację, odtwarzacz i napisy, także w układzie o szerokości 320 px.

Polecenia do uruchomienia z katalogu głównego repozytorium.

```sh
(cd backend && ./gradlew test)
(cd frontend && npm install --no-package-lock && npm run build && npx playwright install chromium && npm run test:browser)
docker compose --env-file .env.example -f compose.yaml config --quiet
docker build -t poetry-app-backend:local ./backend
docker build -t poetry-app-frontend:local ./frontend
```

## CI i obrazy Docker

[Workflow CI](.github/workflows/ci.yml) waliduje Compose, uruchamia testy backendu i buduje frontend oraz oba obrazy Docker. [Workflow publikacji](.github/workflows/publish-images.yml) publikuje obrazy backendu i frontendu w GHCR po zmianach w `backend/`, `frontend/` lub w konfiguracji publikacji na `main`. Każdy obraz otrzymuje tagi `latest` oraz `sha-<skrót commita>`.

## Wdrożenie

Na QNAP Docker Compose uruchamia trzy usługi. Frontend serwuje statyczny build przez Nginx, backend udostępnia API i czyta pliki multimedialne, a PostgreSQL działa w wewnętrznej sieci bazy. Publiczny ruch przechodzi przez Cloudflare Tunnel i istniejące reverse proxy Nginx. Compose korzysta ze współdzielonej sieci `poetrystream_shared-net` bez publikowania portów usług na hoście.

Dane PostgreSQL znajdują się w `postgres-data/`. `incoming/` jest montowany tylko do odczytu, a `media/` służy do przechowywania zaimportowanych nagrań i portretów. Katalogi są niezależne od cyklu życia kontenerów.

W katalogu wdrożenia przygotować `.env` na podstawie [.env.example](.env.example). Ustawić dane bazy, adres publiczny w `CORS_ALLOWED_ORIGINS` i wybrany `IMAGE_TAG`. Po sprawdzeniu dostępności obrazów w GHCR uruchomić poniższe polecenia.

```sh
docker compose --env-file .env -f compose.yaml config --quiet
docker compose --env-file .env -f compose.yaml pull
docker compose --env-file .env -f compose.yaml up -d
docker compose --env-file .env -f compose.yaml ps
```

Sposób sprawdzenia stanu backendu, katalogu i odtwarzania opisano w [dokumentacji wdrożonej demonstracji](docs/MVP_ACCEPTANCE.md#sprawdzenie-backendu-i-katalogu).

## Dalszy rozwój

- Globalny odtwarzacz audio działający podczas nawigacji po aplikacji.
- Precyzyjna synchronizacja tekstów i tłumaczeń z nagraniami.
- Kolekcje tematyczne i katalogowanie poezji według epok.
- Odkrywanie utworów według nastroju.
- Rozbudowane materiały edukacyjne.
- Zapisywanie ulubionych utworów.
- Pełna polska i angielska wersja interfejsu.
- Panel administracyjny do zarządzania katalogiem i publikacją treści.

Globalny odtwarzacz i precyzyjną synchronizację napisów zaplanowano po MVP i uzyskaniu finansowania. [Roadmapa](ROADMAP.md)

## Dokumentacja

- [Backlog](docs/PRODUCT_BACKLOG.md)
- [Import katalogu](docs/CATALOG_IMPORT_19_8.md)
- [Import portretów](docs/CREATOR_PORTRAITS.md)
- [Nawigacja katalogowa](docs/CATALOG_NAVIGATION_19_8_1.md)
- [Import tekstów i tłumaczeń](docs/TRANSCRIPT_IMPORT_19_9.md)
- [Raport testów MVP i checklista](docs/MVP_ACCEPTANCE.md)
- [Archiwum wcześniejszych prac i instrukcji wdrożeniowych](https://github.com/Widlakolak/poetry-app/blob/85710b2449919f608dfdef740a593a31a941deb8/README.md#deployment-qnap)
