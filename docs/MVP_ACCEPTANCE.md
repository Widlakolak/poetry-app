# Poetry App - końcowy odbiór MVP (19.11)

**Końcowy odbiór demonstracji pozostaje otwarty.** Przegląd techniczny z 8 grudnia 2026 r. rozpoczęto od `main` na commicie `85710b2` (PR #31). Testy etapu 19.11 wykonano lokalnie i w GitHub Actions. Wyniki z QNAP pochodzą z wcześniejszych odbiorów.

[Demonstracja](https://workdone.qzz.io/) | [README](../README.md) | [Roadmapa](../ROADMAP.md) | [Backlog](PRODUCT_BACKLOG.md)

## Zakres demonstracji

- Ekran główny pokazuje Wiersz na dziś, Poetów, Artystów i Wybrane dla Ciebie. Wyróżniony film jest stały. Kafle z nagraniami prowadzą do stron nagrań.
- Biblioteka i wyszukiwarka korzystają z opublikowanego katalogu. Z nagrań można przejść do powiązanych utworów i twórców. Adresy nagrań mają slugi, a zachowane adresy UUID kierują do nich z parametrami i fragmentem adresu.
- Odtwarzanie obejmuje lokalne MP3 i MP4 z HTTP Range, MP3 z archive.org oraz widoczny odtwarzacz YouTube z linkiem do źródła.
- Na stronach nagrań są dostępne opublikowane ścieżki PL/EN. Podświetlenie i przewijanie wykorzystują czas odtwarzania. Pełne znaczniki początku i końca pozwalają odczytać zapisane czasy. Ścieżki demonstracyjne 19.10 mają synchronizację orientacyjną oraz status `DRAFT`.
- Edukacja zawiera sześć kategorii z propozycjami i odnośnikami do dopasowanych pozycji w katalogu. Ulubione pokazują informację o planowanej funkcji.

## Wcześniejsze odbiory na QNAP

| Etap | Wynik odbioru |
| --- | --- |
| 19.6 i 19.7 | Wdrożone i odebrane. Sprawdzono odtwarzacz i napisy, portrety, zastępcze ikony, przewijanie kafli i widok telefonu. [Portrety](CREATOR_PORTRAITS.md) |
| 19.8 | 12/12 testów importu i 9/9 testów po archiwizacji. W katalogu 12 publicznych nagrań, 5 zarchiwizowanych i jedna publiczna wersja słuchowiska Broniewskiego. Wycofane interpretacje zniknęły z biblioteki i wyszukiwarki. [Aktualizacja katalogu](CATALOG_IMPORT_19_8.md) |
| 19.8.1 | 20/20. Potwierdzono powiązania katalogowe, slugi, przekierowania UUID, komunikaty przy brakach, zachowanie treści, obsługę na telefonie oraz działanie odtwarzacza, napisów i wyszukiwarki. [Nawigacja](CATALOG_NAVIGATION_19_8_1.md) |
| 19.9 i 19.9.1 | Import 14 prywatnych ścieżek dla siedmiu nagrań w trybie zgodnego odczytu. Dodano 241 segmentów PL i 242 EN (483 łącznie). Ponowny import zwrócił 14 `UNCHANGED`, bez konfliktów i błędów. Snapshoty potwierdziły zachowanie wcześniejszych danych. [Import napisów](TRANSCRIPT_IMPORT_19_9.md) |
| 19.10 | Publikacja odebrana. Ścieżki 14/14 oraz testy funkcjonalne 12/12, łącznie 26/26. [Publikacja napisów](TRANSCRIPT_IMPORT_19_9.md#etap-1910---orientacyjna-synchronizacja-i-publikacja-napisów-plen) |

Odbiór 19.10 objął PL i EN dla nagrań Autoportret radosny, Złudzenia popularności, O jesieni, jesieni..., Makbet (fragmenty), Komuna paryska, Sen oraz Tren Fortynbrasa. W próbach funkcjonalnych potwierdzono podświetlanie i przewijanie wersów, pauzę, wznowienie, przewijanie nagrania, płynną zmianę języka, włączanie i wyłączanie napisów, czytelność na telefonie, dane tłumacza tam, gdzie zostały podane, oznaczenie synchronizacji orientacyjnej oraz zachowanie napisów Prufrocka i Okularów.

## Wyniki przeglądu technicznego

| Obszar | Wynik |
| --- | --- |
| Struktura i konfiguracja backendu | Spring Boot 4.0.2 i Java 21. Domyślna konfiguracja korzysta z H2. Profil `prod` wymaga danych połączenia z PostgreSQL, waliduje schemat przez Hibernate, uruchamia Flyway z V5 i udostępnia Actuator `health` oraz `info`. |
| API i publikacja | Publiczne endpointy `/api/v1/media`, `/api/v1/works` i `/api/v1/creators` są odczytowe. Zarchiwizowane nagrania są pomijane w katalogu, a ich adresy i strumienie zwracają 404. Widoczność ścieżki (`public_visible`) i status tekstu są niezależne. |
| Media | MP3 i MP4 są serwowane jako pliki z katalogu `media`. HTTP Range zwraca `206` dla obu formatów. Brak pliku zwraca 404. Odtwarzacz YouTube na stronie nagrania używa IFrame Player API i umożliwia przejście do źródła. |
| Napisy | Ścieżki PL/EN mają oddzielne segmenty i opcjonalnego tłumacza. Przy komplecie znaczników odtwarzacz używa zapisanych czasów, a przy braku znaczników pokazuje synchronizację orientacyjną po odczytaniu długości nagrania. Jeśli czas odtwarzania jest niedostępny, tekst można czytać ręcznie. |
| Frontend | Sprawdzono stronę główną, Bibliotekę, wyszukiwarkę, Edukację, widoki powiązanych encji i adresy nagrań. Widoki katalogu obsługują brak danych i błędy API, w tym brak biografii i opisu oraz niedostępne źródło nagrania. Aktualne testy obejmują nawigację, odtwarzacz i napisy także przy szerokości 320 px. |
| Compose i GitHub Actions | Baza jest w wewnętrznej sieci Compose, a aplikacja korzysta z istniejącej sieci współdzielonej. `incoming` jest montowany tylko do odczytu. CI waliduje Compose, testuje backend i buduje frontend oraz kontenery. Publikacja GHCR z `main` nadaje tagi `latest` i `sha-<skrót commita>`. [Publikacja dla `85710b2`](https://github.com/Widlakolak/poetry-app/actions/runs/47958198168) |

Lokalny przegląd nie wykazał błędu aplikacji wymagającego poprawki przed prezentacją. Uwagi dotyczące Playwright w CI, lockfile npm i adresów profili zapisano w [backlogu](PRODUCT_BACKLOG.md#uwagi-z-przeglądu-1911).

### Porządek w repozytorium

W plikach śledzonych i w przejrzanej historii nie znaleziono zapisanych haseł, tokenów, prywatnej konfiguracji, produkcyjnego `.env`, kopii bazy, źródłowych MP3/MP4, plików z przygotowanymi napisami ani przypadkowych wyników kompilacji. Gitleaks przeskanował 45 commitów bazowych oraz zmiany przygotowane do commita. `.env.example` zawiera wartości przykładowe. SQL w repozytorium to migracje i dane demonstracyjne V5. JAR w `backend/gradle/wrapper/` jest częścią Gradle Wrappera.

`.gitignore` obejmuje katalogi robocze używane przez Compose i import, kopie bazy, MP3/MP4 oraz wyniki TypeScript i Playwright. Sprawdzono reguły poleceniem `git check-ignore`. Oba pliki `.dockerignore` dopuszczają wejścia potrzebne do budowania obrazów i wykluczają lokalną konfigurację. Migracje i dane testowe zachowano.

## Wyniki lokalne

| Weryfikacja | Wynik |
| --- | --- |
| Backend `./gradlew --no-daemon --offline test bootJar` | 91/91 testów, 14 zestawów, 0 pominiętych. JDK 21 i lokalny cache Gradle. |
| Frontend `npm install --no-package-lock` oraz `npm run build` | Sukces. Node.js 22, TypeScript i Vite. |
| Istniejące `npm run test:browser` | 8/8 w Chromium. Przeglądarka korzystała z przykładowych odpowiedzi API, plików testowych i atrap IFrame API, zgodnie ze specyfikacją testów. |
| `docker compose --env-file .env.example -f compose.yaml config --quiet` | Sukces. Walidacja pliku wdrożeniowego. |
| Obraz Docker frontendu | Zbudowany lokalnie przy użyciu cache npm i tymczasowej kopii Dockerfile do instalacji offline. Nginx uruchomił się i serwował stronę pod bezpośrednim adresem nagrania. Pierwszą próbę przerwano na instalacji zależności po wyczerpaniu wolnego miejsca w środowisku testowym. |
| Obraz Docker backendu | Zwykły build zatrzymał się na błędzie rozpoznawania `services.gradle.org` wewnątrz kontenera. Próba z cache Gradle osiągnęła limit miejsca lokalnego Dockera. Poza Dockerem kompilacja `bootJar` i start aplikacji się powiodły. |
| Lokalne uruchomienie z README | `bootRun` z domyślną bazą H2 i serwer Vite z przekazywaniem `/api` zadziałały na wolnych portach środowiska. |
| Start profilu `prod` z lokalnym PostgreSQL 17.12 | Start zakończony. Flyway wykonał V1-V9 na świeżej bazie, Actuator zwrócił `UP` po zwolnieniu miejsca zajętego przez próbę budowania obrazów. |
| Dodatkowa próba z PostgreSQL i frontendem | API zwróciło katalog i publiczne napisy PL/EN, pominęło ścieżkę prywatną oraz nagranie archiwalne. Syntetyczne MP3 i MP4 zwróciły `206` i prawidłowe nagłówki Range. Brak pliku oraz dostęp do archiwum zwróciły `404`. W Chromium przy 320 px działały odtwarzanie i przewijanie obu plików, zmiana napisów, przekierowanie UUID, wyszukiwanie i Edukacja. |

## Wyniki CI

W CI dla PR #32 przeszły walidacja Compose, testy backendu, produkcyjny build frontendu i budowanie obu obrazów z repozytoryjnych Dockerfile. [Wyniki CI](https://github.com/Widlakolak/poetry-app/actions/runs/47961445379)

## Znane ograniczenia MVP

- Synchronizacja 14 nowych ścieżek z etapu 19.10 jest orientacyjna. Publikacja ścieżki pozostawia status `DRAFT`. Interfejs pozostaje polski.
- Przy braku ścieżki językowej jej przycisk jest nieaktywny. Biografie i opisy zależą od danych dostępnych dla danej pozycji.
- Wyszukiwanie obejmuje metadane pobrane do przeglądarki. Wybrane dla Ciebie korzysta z kolejności katalogu i reguły dostępności odtwarzacza. Ulubione są stroną informacyjną.
- Odtwarzanie materiałów zewnętrznych zależy od usług źródłowych i przeglądarki. W środowisku testowym użyto Chromium i plików syntetycznych. Dostępność rzeczywistych materiałów QNAP, osadzeń YouTube i MP3 z archive.org oraz zachowanie na fizycznym telefonie należą do końcowego odbioru.
- Globalny miniodtwarzacz i precyzyjna synchronizacja PL/EN są przewidziane po MVP i uzyskaniu finansowania. [Dalszy zakres](../ROADMAP.md#dalszy-rozwój)

## Sprawdzenie backendu i katalogu

Stan backendu sprawdza się z katalogu wdrożenia na QNAP, wewnątrz kontenera `poetryapp-backend`. Oczekiwana odpowiedź zawiera `"status":"UP"`. Z publicznego adresu można sprawdzić API katalogu.

```sh
docker compose --env-file .env -f compose.yaml ps
docker compose --env-file .env -f compose.yaml exec -T poetryapp-backend \
  wget -qO- http://127.0.0.1:8080/actuator/health
```

Wybierz nagranie lokalne z odpowiedzi katalogu. Z jego pól `slug` i `id` odczytasz adres widoku i ścieżkę strumienia. Przy braku `UP` sprawdź stan usług i logi backendu.

```sh
base='https://workdone.qzz.io'
curl -fsS "$base/api/v1/media?size=100"
curl -fsS "$base/api/v1/works?size=100"
curl -fsS "$base/api/v1/creators?role=POET&size=100"
curl -fsS "$base/api/v1/creators?role=ARTIST&size=100"

recording_id='UUID_LOKALNEGO_NAGRANIA_Z_KATALOGU'
curl -fsS "$base/api/v1/media/$recording_id/transcripts"
curl -fsS -D - -o /dev/null -H 'Range: bytes=0-1023' \
  "$base/api/v1/media/$recording_id/stream"
```

W katalogu `content` powinno zawierać tylko publiczne pozycje, a `totalElements` powinno wynosić 12 przy katalogu utrzymanym od etapu 19.8. Ponów próbę Range dla jednego MP3 i jednego MP4. Oczekuj `206 Partial Content`, `Accept-Ranges: bytes`, nagłówka `Content-Range` oraz `audio/mpeg` albo `video/mp4`. W przeglądarce otwórz `/nagrania/{slug}` i sprawdź odtwarzanie, pauzę oraz skok do innego fragmentu. W katalogu 19.10 sprawdź także publiczne PL i EN oraz oznaczenie synchronizacji orientacyjnej.

## Checklista końcowego odbioru

Do wykonania na komputerze i fizycznym telefonie z publicznego adresu demonstracji.

- [ ] Sprawdź kolejność sekcji na stronie głównej, portrety, przewijanie kafli i odtwarzanie wyróżnionego filmu. Na telefonie sprawdź czytelność i obsługę dotykową.
- [ ] Przejdź między poetą, wykonawcą, utworem i konkretnym nagraniem. Odśwież stronę ze slugiem, sprawdź stary link UUID i widok przy brakującym opisie lub biografii.
- [ ] Otwórz Bibliotekę i wyszukaj tytuł lub nazwisko, także bez znaków diakrytycznych. Sprawdź brak pozycji wycofanych i jedną publiczną wersję słuchowiska Broniewskiego.
- [ ] Odtwórz MP3, MP4 i YouTube. Sprawdź pauzę, wznowienie i przewinięcie. Sprawdź również MP3 z archive.org oraz link źródłowy YouTube.
- [ ] Na nagraniu z 19.10 przełącz PL/EN podczas odtwarzania, wyłącz i włącz napisy, a następnie przewiń nagranie. Sprawdź podświetlenie, przewijanie, oznaczenie orientacyjne i dane tłumacza, jeśli są podane. Otwórz także Prufrocka i Okulary.
- [ ] Rozwiń kategorię w Edukacji i otwórz pozycję z nagraniem. Sprawdź czytelność pozycji bez powiązania oraz informację w Ulubionych.
- [ ] Odnotuj urządzenie, przeglądarkę, wynik odbioru i zauważone problemy.

## Wdrożenie i oznaczenie wydania

PR #32 obejmował dokumentację i reguły ignorowania. Po scaleniu zmiany `.dockerignore` uruchomiły publikację obrazów w GHCR. Do odbioru wystarcza wdrożona wersja 19.10, bez odtwarzania kontenerów, migracji i ponownego importu. [Publikacja po scaleniu](https://github.com/Widlakolak/poetry-app/actions/runs/47962173095)

W repozytorium nie ma wcześniejszych tagów ani GitHub Releases. Frontend ma wersję `0.1.0`, backend `0.1.0-SNAPSHOT`, a obrazy są oznaczane `latest` i `sha-<skrót commita>`. Proponowany tag pierwszego demonstracyjnego wydania to `v0.1.0-mvp`. Po odbiorze należy wskazać nim zatwierdzony commit na `main`. W tym etapie tag i GitHub Release jeszcze nie powstają.

## Zmienione pliki w PR #32

- `README.md` - aktualny zakres MVP, architektura, instrukcja uruchomienia, testy i wdrożenie.
- `ROADMAP.md`, `docs/PRODUCT_BACKLOG.md` - stan odbiorów i uwagi techniczne.
- `docs/MVP_ACCEPTANCE.md` - raport, kroki weryfikacji i checklista końcowego odbioru.
- `docs/TRANSCRIPT_IMPORT_19_9.md` - potwierdzenie wykonanej publikacji.
- `.gitignore`, `backend/.dockerignore`, `frontend/.dockerignore` - reguły dla danych lokalnych, artefaktów i kontekstów obrazów.
