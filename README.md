# Poetry App

Poetry App pozwala odkrywać poezję przez interpretacje audio i wideo, teksty oraz tłumaczenia. Łączy nagrania z utworami, poetami i wykonawcami. Powstaje z myślą o odbiorcach indywidualnych, uczniach, nauczycielach, bibliotekach i instytucjach kultury.

[Otwórz demonstrację](https://workdone.qzz.io/) | [Końcowy odbiór MVP](docs/MVP_ACCEPTANCE.md) | [Roadmapa](ROADMAP.md)

Wersja demonstracyjna działa na QNAP. Właściciel odebrał publikację napisów PL/EN w etapie 19.10 (14/14 ścieżek i 12/12 testów funkcjonalnych). Końcowy odbiór etapu 19.11 czeka na potwierdzenie właściciela.

## Co działa w MVP

- **Ekran główny.** Wiersz na dziś to jeden stały, wyróżniony film, odtwarzany na miejscu. Dalej są przewijane kafle poetów, wykonawców i sekcja Wybrane dla Ciebie, która pokazuje najnowsze nagrania z katalogu według stałej reguły, bez personalizacji i AI.
- **Katalog i Biblioteka.** Opublikowane nagrania, profile poetów i wykonawców oraz strony utworów są połączone bezpośrednimi linkami. Strony nagrań mają adresy ze slugiem. Wcześniejsze adresy UUID przekierowują do aktualnych adresów.
- **Wyszukiwarka.** Filtrowanie opublikowanych metadanych po tytułach i nazwiskach, także bez polskich znaków.
- **Odtwarzanie.** Lokalne MP3 i MP4 z przewijaniem przez HTTP Range, osadzone filmy YouTube oraz obsługiwane zewnętrzne MP3 z archive.org.
- **Napisy.** Gdy ścieżki są dostępne, można przełączać PL i EN oraz włączyć lub wyłączyć tekst bez przerywania odtwarzania. Odtwarzacz podświetla i przewija wersy. Dla ścieżek demonstracyjnych z etapu 19.10 stosuje synchronizację orientacyjną. Ścieżki z pełnym zestawem znaczników korzystają z zapisanych czasów, a status weryfikacji jest podawany oddzielnie.
- **Edukacja.** Sześć kategorii z propozycjami lektur i linkami do utworów lub nagrań dostępnych w katalogu. Układ aplikacji działa na komputerze i telefonie.

## Ograniczenia i plan

Interfejs jest po polsku, a dostępność biografii, opisów, nagrań i napisów zależy od zawartości katalogu. Ulubione to obecnie widok informacyjny. Wyszukiwanie działa na pobranych metadanych katalogu. Odtwarzanie źródeł zewnętrznych zależy od dostępności usług i zgody na osadzanie filmu. Dla YouTube dostępny jest link do źródła, a przy braku danych o czasie tekst pozostaje dostępny do czytania.

Globalny miniodtwarzacz (20) i precyzyjna synchronizacja napisów PL/EN (20.1) są zaplanowane poza obecnym MVP. Kolekcje, nastroje, rozbudowa edukacji, zapisywanie ulubionych, interfejs PL/EN i panel administratora są opisane w [roadmapie](ROADMAP.md) i [backlogu](docs/PRODUCT_BACKLOG.md).

## Architektura

- `frontend/` - React, TypeScript i Vite. Nginx serwuje statyczny build i obsługuje bezpośrednie wejścia na podstrony.
- `backend/` - modularny monolit w Javie 21 i Spring Boot 4.0.2, budowany przez Gradle Kotlin DSL. Udostępnia publiczne API katalogu tylko do odczytu oraz komendy importu uruchamiane oddzielnie.
- Dane katalogu przechowuje PostgreSQL 17, a migracje wykonuje Flyway. Pliki nagrań i portrety są przechowywane poza Git, obrazami i bazą. Compose montuje `incoming` tylko do odczytu i oddzielny katalog `media` dla plików po imporcie.
- GitHub Actions weryfikuje Compose, wykonuje testy backendu i buduje frontend oraz obrazy. Oddzielny workflow publikuje obrazy do GHCR.

## Uruchomienie lokalne

Wymagania to JDK 21, Node.js 22 i npm. W pierwszym terminalu uruchom backend z domyślną, pustą bazą H2 w pamięci na porcie `8080`.

```sh
cd backend
./gradlew bootRun
```

W drugim terminalu, z katalogu głównego repozytorium, uruchom Vite z przekazywaniem `/api` do backendu.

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

Otwórz adres podany przez Vite (domyślnie `http://localhost:5173`). Do uruchomienia z własnym PostgreSQL użyj profilu `prod` oraz zmiennych `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` i `CORS_ALLOWED_ORIGINS`. Profil ten uruchamia również migrację V5 z wersjonowanymi danymi demonstracyjnymi. Wyróżniony film z QNAP i materiały z późniejszych importów wymagają osobnych danych i plików.

## Testy

```sh
(cd backend && ./gradlew test)
(cd frontend && npm install --no-package-lock && npm run build && npx playwright install chromium && npm run test:browser)
docker compose --env-file .env.example -f compose.yaml config --quiet
docker build -t poetry-app-backend:local ./backend
docker build -t poetry-app-frontend:local ./frontend
```

Wyniki przeglądu 19.11, zakres testów lokalnych i kroki końcowego odbioru są w [raporcie odbioru](docs/MVP_ACCEPTANCE.md#wyniki-lokalne).

## Wdrożenie

Na QNAP `compose.yaml` korzysta z obrazów w GHCR, prywatnej sieci bazy i istniejącej sieci współdzielonej z Nginx oraz Cloudflare Tunnel. Compose nie publikuje portów na hoście. Workflow publikacji uruchamia się po zmianach w `backend/`, `frontend/` lub w samym workflow na `main`. Obrazy mają tag `latest` oraz `sha-<skrót commita>`.

Operator przygotowuje `.env` na podstawie [.env.example](.env.example), wpisuje hasło bazy i adres publiczny oraz wybiera `IMAGE_TAG`. Z katalogu wdrożenia sprawdza konfigurację poleceniem `docker compose --env-file .env -f compose.yaml config --quiet`. Przy zatwierdzonej aktualizacji pobiera obrazy poleceniem `docker compose --env-file .env -f compose.yaml pull`, uruchamia je przez `docker compose --env-file .env -f compose.yaml up -d` i sprawdza `docker compose --env-file .env -f compose.yaml ps`. Weryfikacja backendu i katalogu jest opisana w [raporcie odbioru](docs/MVP_ACCEPTANCE.md#sprawdzenie-backendu-i-katalogu).

[Import katalogu](docs/CATALOG_IMPORT_19_8.md) | [Import portretów](docs/CREATOR_PORTRAITS.md) | [Nawigacja katalogu](docs/CATALOG_NAVIGATION_19_8_1.md) | [Import i publikacja napisów](docs/TRANSCRIPT_IMPORT_19_9.md) | [Archiwum wcześniejszych etapów](https://github.com/Widlakolak/poetry-app/blob/85710b2449919f608dfdef740a593a31a941deb8/README.md#deployment-qnap)
