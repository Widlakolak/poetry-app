# Etap 19.9 - import tekstów i tłumaczeń PL/EN na QNAP

Etapy 19.9 i 19.9.1 wdrożono i odebrano na QNAP. Po aktualizacji backendu
import wykonano w trybie `compatible`. Dodano 14 ścieżek
dla 7 nagrań, po 7 ścieżek PL i EN. Zapisano 241 segmentów PL i 242 EN
(483 łącznie). Każda nowa ścieżka ma status `DRAFT`, `public_visible = false`,
offset 0 i segmenty bez znaczników czasu.

Ponowny import zwrócił 14 `UNCHANGED`, bez konfliktów i błędów.
Porównanie snapshotów potwierdziło zachowanie wszystkich wcześniejszych
rekordów. Przed publikacją publiczne API pomijało nowe szkice. Wyniki
publikacji i procedurę etapu 19.10 opisano na końcu dokumentu.

## Manifest i materiały

Katalog roboczy to `/share/CACHEDEV1_DATA/Container/poetryapp/prepared`.
Manifest właściciela znajduje się w `prepared/metadata/poetryapp-transcripts-19.9.json`.
Pliki źródłowe to TXT w UTF-8 pod `prepared/transcripts`. Do uruchomienia
wystarczą manifest i pliki TXT.

Poniższy przykład używa syntetycznego nagrania i sumy dla pliku zawierającego
`Testowy wers.` zakończonego LF. Użyj gotowego manifestu właściciela.

```json
{
  "version": 1,
  "tracks": [
    {
      "mediaId": "00000000-0000-4000-8000-000000000001",
      "workSlug": "utwor-testowy",
      "languageCode": "pl",
      "source": "transcripts/utwor_testowy_pl.txt",
      "sha256": "c804eae4d0497dc5b276d576c3f5a1bbaf87a1bcd429c2cc2e4946d2deec286b",
      "translatorName": null
    }
  ]
}
```

- `mediaId` to UUID opublikowanego nagrania. `workSlug` pochodzi z katalogu
  utworów i musi odpowiadać istniejącemu powiązaniu tego utworu z nagraniem.
- Każda para `mediaId` i `languageCode` (`pl` lub `en`) występuje raz.
  W razie powtórzenia odrzucane są wszystkie wystąpienia danej pary.
- `source` to ścieżka względem `prepared/`. Ścieżki bezwzględne, elementy
  `..` i dowiązania symboliczne są odrzucane. Limit manifestu i każdego TXT
  wynosi 256 KiB. Manifest może mieć do 1000 wpisów, a tekst do 10 000 wersów.
- `sha256` powstaje z oryginalnych bajtów. Zmiana końców linii lub dodanie
  końcowego znaku nowej linii wystarczy, aby suma się zmieniła.
- `translatorName` przechowuje podaną nazwę lub `null`. W angielskim
  przekładzie Trenu Fortynbrasa sprawdź nazwiska Czesława Miłosza i Petera
  Dale'a Scotta zgodnie z wartością zapisaną w manifeście.

Pełny tekst zachowuje interpunkcję, odstępy, znaki końca linii i układ zwrotek.
Segmenty zachowują kolejność i treść niepustych wersów. Puste wiersze
oddzielające zwrotki pozostają w `full_text`. Każdy język ma własną liczbę
segmentów. Raport liczy znaki Unicode pełnego tekstu, w tym znaki końca linii.

| Utwór | Slug utworu | UUID nagrania |
| --- | --- | --- |
| Autoportret radosny | `autoportret-radosny` | `72d79a77-b02e-4157-bb10-068b977dfc5c` |
| Złudzenia popularności | `zludzenia-popularnosci` | `d50e2582-6478-4132-a605-13ac07ff1fa6` |
| O jesieni, jesieni... | `o-jesieni-jesieni` | `e897bd95-75ce-4911-a0ca-60d1b8b6a3f6` |
| Makbet (fragmenty) | `makbet-fragmenty` | `e50069fa-a6ae-4605-9680-17a6cf0883f4` |
| Komuna paryska | `komuna-paryska` | `814609e7-078b-4d56-b7f4-080a80a33271` |
| Sen | `sen` | `576a370b-2fb0-4ade-8e80-9d99a1fa5313` |
| Tren Fortynbrasa | `tren-fortynbrasa` | `39520767-4c9d-4b1f-a895-fc38d404b8e5` |

Przykładowo `sen` to slug utworu, a tytuł powiązanego nagrania to
„Białoszewski - Sen Peszek”. Porównuj slug utworu i UUID nagrania z tabelą.

## Kopia zapasowa i stan przed importem

W sesji SSH na QNAP wykonaj kopię PostgreSQL i sprawdź jej spis za pomocą
`pg_restore -l`. Zachowaj kopię poza `prepared` i poza katalogami publicznymi.

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
compose() { docker compose --env-file .env -f compose.yaml "$@"; }
pg() {
  compose exec -T poetryapp-postgres sh -c \
    'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' sh "$@"
}

compose config --quiet || exit 1
umask 077
mkdir -p backups || exit 1
stamp=$(date +%Y%m%d-%H%M%S)
backup="backups/poetryapp-before-19.9-$stamp.dump"
compose exec -T poetryapp-postgres sh -c \
  'exec pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$backup" || exit 1
test -s "$backup" || exit 1
compose exec -T poetryapp-postgres pg_restore -l < "$backup" >/dev/null || exit 1
```

Zapisz listę identyfikatorów i sum kontrolnych dotychczasowych ścieżek,
segmentów i nagrań. Pozwoli to sprawdzić także archiwum, bez wypisywania
treści napisów.

```sh
snapshot_19_9() {
  pg -At <<'SQL'
SELECT 'track', t.id, md5(to_jsonb(t)::text) FROM transcript t;
SELECT 'segment', s.id, md5(to_jsonb(s)::text) FROM transcript_segment s;
SELECT 'recording', m.id, md5(to_jsonb(m)::text) FROM media_item m;
SQL
}

baseline="backups/poetryapp-19.9-before-$stamp.txt"
snapshot_19_9 > "$baseline" || exit 1
```

## Aktualizacja obrazu backendu

Po scaleniu PR i udanej publikacji w GHCR sprawdź `IMAGE_TAG` w istniejącym
wdrożeniu. Jeśli używasz przypiętego tagu, wybierz tag odpowiadający
opublikowanemu obrazowi z poprawką 19.9.1. Odtwórz kontener backendu z nowego obrazu.

```sh
compose pull poetryapp-backend || exit 1
compose up -d --no-deps poetryapp-backend || exit 1
compose ps
compose logs --tail=80 poetryapp-backend
compose exec -T poetryapp-backend \
  wget -qO- http://127.0.0.1:8080/actuator/health
```

Poczekaj na status `UP` z Actuatora wewnątrz kontenera. Publiczny adres
`/actuator/health` jest obsługiwany przez frontend. Import korzysta ze
schematu wdrożonego w poprzednich etapach.

## Diagnostyka odczytu na QNAP

Pierwotny importer wymagał `SecureDirectoryStream` i przy błędzie
odczytu zwracał ogólny komunikat. Na QNAP użytkownik `spring` mógł
odczytać manifest i wszystkie 14 plików przez `sha256sum`. W lokalnym
obrazie `eclipse-temurin:21-jre-alpine` z Java 21.0.13.1 odtworzono
ten sam błąd importera. Java zgłosiła brak obsługi operacji `openat`
w swoim providerze NIO i zwróciła zwykły `DirectoryStream`. Odczyt tego
samego pliku przez ścieżkę działał. Na QNAP potwierdzono działanie trybu
`compatible` i zakończono import.

Sprawdź odczyt manifestu w jednorazowym kontenerze z montowaniem `ro`
i użytkownikiem z obrazu. Polecenie pokazuje tożsamość użytkownika,
metadane katalogów i sumę kontrolną.

```sh
manifest='metadata/poetryapp-transcripts-19.9.json'
compose run --rm --no-deps -T \
  -v "$PWD/prepared:/data/prepared:ro" \
  --entrypoint sh poetryapp-backend \
  -c 'id; ls -ld /data/prepared /data/prepared/metadata /data/prepared/transcripts
      sha256sum "/data/prepared/$1"' sh "$manifest"
```

W logach `NOT_FOUND` wskazuje brak pliku lub katalogu, `ACCESS_DENIED`
brak uprawnień, a `SYMBOLIC_LINK` dowiązanie symboliczne. Pozostałe
komunikaty rozróżniają `UNSUPPORTED_OPERATION`, `NOT_DIRECTORY`,
`NOT_REGULAR_FILE` i `IO_ERROR`. Komunikat podaje etap i ścieżkę.

Domyślny tryb `secure` otwiera pliki względem deskryptorów katalogów.
Gdy środowisko zgłasza brak obsługi `SecureDirectoryStream`, jawnie podaj
`--app.transcripts.file-access=compatible`. Tryb zgodny sprawdza każdy
element ścieżki bez podążania za dowiązaniami i używa `NOFOLLOW_LINKS`
przy otwieraniu pliku. Błędy uprawnień i dowiązania nadal kończą się błędem.

Tryb zgodny opiera się na stabilności drzewa katalogów na hoście. Montowanie
`ro` chroni przed zapisem z kontenera. Operator musi pozostawić `prepared`
i jego zawartość bez zmian podczas dry-run i importu, ponieważ osobne
sprawdzenie ścieżki i otwarcie pliku pozostawiają możliwość podmiany
katalogu przez proces na hoście.

## Sprawdzenie plików i ponowny dry-run

```sh
manifest='metadata/poetryapp-transcripts-19.9.json'
test -f "prepared/$manifest" || exit 1
find prepared/transcripts -type f -iname '*.txt' -print

transcripts_19_9() {
  compose run --rm --no-deps -T \
    -v "$PWD/prepared:/data/prepared:ro" poetryapp-backend \
    --spring.main.web-application-type=none \
    --spring.flyway.enabled=false \
    "--app.transcripts.manifest=$manifest" "$@"
}
transcripts_19_9 --app.transcripts.mode=preview --app.transcripts.file-access=compatible
```

Sprawdź, czy użytkownik kontenera backendu ma odczyt plików i dostęp
do katalogów. Polecenie korzysta z istniejącego kontenera PostgreSQL.
Montuje `prepared` tylko do odczytu na czas jednorazowego uruchomienia.
Tryb `preview` jest domyślny i sprawdza pliki, sumy SHA-256, kodowanie,
powiązania i istniejące ścieżki bez zapisu. Porównaj UUID, tytuły, języki,
źródła oraz liczbę znaków i segmentów w raporcie. Dla przygotowanego
manifestu oczekiwano 241 nowych segmentów PL i 242 EN, razem 483.

## Właściwy import

Po zaakceptowaniu dry-run uruchom polecenie z tym samym manifestem,
trybem odczytu i zestawem plików.

```sh
transcripts_19_9 --app.transcripts.mode=import --app.transcripts.file-access=compatible
```

| Wynik | Znaczenie |
| --- | --- |
| `PLAN` | Brakująca ścieżka gotowa do importu. |
| `APPLIED` | Zapisano jeden prywatny szkic z segmentami. |
| `UNCHANGED` | Istnieją już identyczne `full_text` i `translator_name`. |
| `CONFLICT` | Istniejąca ścieżka ma inny tekst lub dane tłumacza. |
| `ERROR` | Wpis, plik, powiązanie lub zapis nie przeszedł sprawdzenia. |

Gdy wszystkie ścieżki są nowe, raport pokazuje 7 nagrań i 14 wyników
`APPLIED`, po 7 na język. Liczniki `recordings`, `pl` i `en` dotyczą
wyników `PLAN` albo `APPLIED` w danym uruchomieniu. `CONFLICT` lub
`ERROR` dają niezerowy kod zakończenia. Każda poprawna ścieżka ma własną
transakcję, więc sprawdź wyniki `APPLIED` także przy niezerowym kodzie.

Przy `ERROR` popraw wskazany plik lub wpis i ponów dry-run. Przy `CONFLICT`
porównaj istniejący tekst i dane tłumacza na podstawie UUID i języka.
Zachowaj istniejący wpis do czasu decyzji właściciela. Ewentualna korekta
bazy lub zamiana istniejącej ścieżki wymaga osobnej, zatwierdzonej operacji.
Po wyjaśnieniu problemów ponów import. Poprawnie zapisane ścieżki
otrzymają `UNCHANGED`.

## Weryfikacja w PostgreSQL i publicznym API

Zapytanie pokazuje wszystkie 14 oczekiwanych par, w tym ewentualne braki.
Dla pierwszego pełnego importu każda para ma identyfikator ścieżki,
`DRAFT`, `public_visible = false`, offset 0, co najmniej jeden segment
i 0 segmentów z czasami. `linked` ma wartość `true`, a nagranie
`PUBLISHED`. Porównaj liczbę segmentów i dane tłumacza z manifestem
oraz raportem.

```sh
pg <<'SQL'
WITH target(work_slug, media_id) AS (
    VALUES
        ('autoportret-radosny', '72d79a77-b02e-4157-bb10-068b977dfc5c'::uuid),
        ('zludzenia-popularnosci', 'd50e2582-6478-4132-a605-13ac07ff1fa6'::uuid),
        ('o-jesieni-jesieni', 'e897bd95-75ce-4911-a0ca-60d1b8b6a3f6'::uuid),
        ('makbet-fragmenty', 'e50069fa-a6ae-4605-9680-17a6cf0883f4'::uuid),
        ('komuna-paryska', '814609e7-078b-4d56-b7f4-080a80a33271'::uuid),
        ('sen', '576a370b-2fb0-4ade-8e80-9d99a1fa5313'::uuid),
        ('tren-fortynbrasa', '39520767-4c9d-4b1f-a895-fc38d404b8e5'::uuid)
)
SELECT target.work_slug, target.media_id, lang.code, m.title,
       m.publication_status, m.transcript_status AS media_transcript_status, EXISTS (
           SELECT 1 FROM work_recording wr
           JOIN literary_work w ON w.id = wr.work_id
           WHERE wr.media_item_id = target.media_id AND w.slug = target.work_slug
       ) AS linked, t.id AS track_id, t.translator_name, t.verification_status,
       t.public_visible, t.start_offset_ms, char_length(t.full_text) AS characters,
       s.segments, s.timed_segments
FROM target
CROSS JOIN (VALUES ('pl'), ('en')) AS lang(code)
LEFT JOIN media_item m ON m.id = target.media_id
LEFT JOIN transcript t ON t.media_item_id = target.media_id AND t.language_code = lang.code
CROSS JOIN LATERAL (
    SELECT count(*) AS segments,
           count(*) FILTER (WHERE start_ms IS NOT NULL OR end_ms IS NOT NULL) AS timed_segments
    FROM transcript_segment WHERE transcript_id = t.id
) s
ORDER BY target.work_slug, lang.code;
SQL
```

Porównaj stan wcześniejszych napisów i nagrań za pomocą `awk` dostępnego
na QNAP. Polecenie wypisuje wiersze z wcześniejszego snapshotu, których
brakuje w późniejszym. Wiersz zawiera identyfikator i sumę kontrolną, więc
pusty wynik potwierdza, że wcześniejsze wpisy zachowały wszystkie pola.

```sh
after="backups/poetryapp-19.9-after-$stamp.txt"
snapshot_19_9 > "$after" || exit 1
LC_ALL=C awk 'FILENAME == ARGV[1] { seen[$0] = 1; next }
  !($0 in seen)' "$after" "$baseline"
```

Sprawdź odpowiedzi `GET /api/v1/media/{uuid}/transcripts` oraz
`GET /api/v1/media/{uuid}/transcript`. Dla opublikowanego nagrania bez
wcześniejszych publicznych ścieżek lista zwraca `[]`, a pojedyncza ścieżka
zwraca 404. Na stronie Prufrocka i Okularów sprawdź dotychczasowe napisy,
przełączanie dostępnych języków, pauzę i przewijanie. Sprawdź również,
czy zarchiwizowane interpretacje nadal są niedostępne publicznie.

## Checklista odbioru

- [x] Wdrożono i odebrano etapy 19.9 i 19.9.1 na QNAP. Tryb `compatible` działa.
- [x] Zaimportowano 14 prywatnych ścieżek `DRAFT` dla 7 nagrań, po 7 PL i EN.
- [x] Potwierdzono 241 segmentów PL i 242 EN. Wszystkie offsety wynoszą 0, a segmenty są bez czasów.
- [x] Ponowny import zwrócił 14 `UNCHANGED`, bez nowych zapisów, konfliktów ani błędów.
- [x] Snapshoty potwierdziły zachowanie wcześniejszych nagrań, ścieżek i segmentów.
- [x] Publiczne API pomijało wszystkie nowe szkice.

## Etap 19.10 - Orientacyjna synchronizacja i publikacja napisów PL/EN

Etap wdrożono i odebrano na QNAP. Właściciel zaakceptował publikację
wszystkich 14 ścieżek PL/EN. Odbiór objął 14/14 testów ścieżek i 12/12
testów funkcjonalnych. Poniższe kroki opisują wykonaną publikację i służą
jako instrukcja dla przyszłych zmian widoczności.

Po odczytaniu długości nagrania odtwarzacz rozkłada wersy każdej wybranej
ścieżki proporcjonalnie do tej długości. Podświetla bieżący wers i przewija
listę. W interfejsie pojawia się komunikat „Synchronizacja orientacyjna”.
Do czasu odczytania długości tekst jest dostępny do czytania. Ścieżki
z kompletem znaczników nadal korzystają z zapisanych czasów.

Publiczne API wybiera widoczne ścieżki opublikowanego nagrania. Odtwarzacz
odczytuje status ścieżki i dane tłumacza z tego API. Pole
`media_item.transcript_status` nie wymaga aktualizacji. Publikacja zmienia
wyłącznie `transcript.public_visible`. Ścieżki pozostają `DRAFT`,
z offsetem 0 i bez znaczników czasu.

### Publikacja po odsłuchu

1. Właściciel odsłuchuje wybrane nagranie i porównuje recytację z plikami PL
   i EN wskazanymi w manifeście importu. W razie
   istotnej rozbieżności, np. obecności dłuższego fragmentu pominiętego w
   recytacji, pozostawia daną ścieżkę prywatną do czasu korekty.
2. Przed zapisem wykonaj [kopię PostgreSQL](#kopia-zapasowa-i-stan-przed-importem)
   i uruchom [zapytanie kontrolne](#weryfikacja-w-postgresql-i-publicznym-api).
   Sprawdź nagranie, powiązanie z utworem, język, tłumacza, `DRAFT`,
   widoczność, offset 0 i brak czasów. Skopiuj `track_id` tylko dla
   zaakceptowanych ścieżek. Dla pojedynczego nagrania wybierz jego dwa
   identyfikatory lub jeden, jeśli odsłuch przeszła tylko jedna ścieżka.
3. W katalogu wdrożenia na QNAP otwórz interaktywną sesję `psql` za
   pomocą zdefiniowanej wyżej funkcji `compose`.

   ```sh
   compose exec poetryapp-postgres sh -c \
     'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
   ```

4. W sesji `psql` wklej poniższy blok. Pomiędzy nawiasami `ARRAY[` i `]`
   wpisz skopiowane UUID ścieżek jako wartości w apostrofach, rozdzielone
   przecinkami. Pusta lista niczego nie zmieni. Zapytanie wstrzyma cały
   zapis, jeśli którykolwiek UUID jest powtórzony lub nie spełnia warunków.

```sql
\set visible true
BEGIN;

WITH requested AS (
    SELECT unnest(ARRAY[
        -- Wpisz UUID ścieżek z kolumny track_id.
    ]::uuid[]) AS track_id
),
eligible AS (
    SELECT t.id, t.media_item_id, t.language_code, t.public_visible
    FROM transcript t
    JOIN media_item m ON m.id = t.media_item_id
    WHERE t.id IN (SELECT track_id FROM requested)
      AND t.media_item_id IN (
          '72d79a77-b02e-4157-bb10-068b977dfc5c', -- Autoportret radosny
          'd50e2582-6478-4132-a605-13ac07ff1fa6', -- Złudzenia popularności
          'e897bd95-75ce-4911-a0ca-60d1b8b6a3f6', -- O jesieni, jesieni...
          'e50069fa-a6ae-4605-9680-17a6cf0883f4', -- Makbet (fragmenty)
          '814609e7-078b-4d56-b7f4-080a80a33271', -- Komuna paryska
          '576a370b-2fb0-4ade-8e80-9d99a1fa5313', -- Sen
          '39520767-4c9d-4b1f-a895-fc38d404b8e5'  -- Tren Fortynbrasa
      )
      AND t.language_code IN ('pl', 'en')
      AND t.verification_status = 'DRAFT'
      AND t.start_offset_ms = 0
      AND (NOT :'visible'::boolean OR m.publication_status = 'PUBLISHED')
      AND EXISTS (
          SELECT 1 FROM transcript_segment s WHERE s.transcript_id = t.id
      )
      AND NOT EXISTS (
          SELECT 1 FROM transcript_segment s
          WHERE s.transcript_id = t.id AND (s.start_ms IS NOT NULL OR s.end_ms IS NOT NULL)
      )
    ORDER BY t.id
    FOR UPDATE OF t
),
changed AS (
    UPDATE transcript t
    SET public_visible = :'visible'::boolean
    FROM eligible e
    WHERE t.id = e.id
      AND e.public_visible IS DISTINCT FROM :'visible'::boolean
      AND (SELECT count(*) FROM eligible) = (SELECT count(*) FROM requested)
    RETURNING t.id, t.public_visible
)
SELECT r.track_id, e.media_item_id, e.language_code,
       e.public_visible AS before_visible,
       COALESCE(c.public_visible, e.public_visible) AS after_visible
FROM requested r
LEFT JOIN eligible e ON e.id = r.track_id
LEFT JOIN changed c ON c.id = r.track_id
ORDER BY e.media_item_id, e.language_code, r.track_id;
```

5. Zatwierdź przez `COMMIT;` po sprawdzeniu, że raport zawiera dokładnie
   wybrane ścieżki w oczekiwanych językach, a każda ma `after_visible = t`.
   Przy pustym wyniku, brakujących danych, powtórzonym UUID lub innej
   wartości wykonaj `ROLLBACK;`. Zachowaj UUID ścieżek, które zmieniły się
   z `f` na `t`, na wypadek wycofania tej publikacji. Ponowienie operacji
   dla już widocznych ścieżek zwraca `t → t` bez ponownego zapisu.
6. Po zatwierdzeniu powtórz zapytanie kontrolne i sprawdź
   `GET /api/v1/media/{uuid}/transcripts`. Lista powinna zawierać wybrane
   ścieżki ze statusem `DRAFT`, danymi tłumaczy i pustymi czasami.
   Porównaj stan pozostałych ścieżek z wynikiem sprzed publikacji.

### Wycofanie publikacji

Wykonaj zapytanie kontrolne i użyj tego samego bloku transakcyjnego.
Ustaw `\set visible false` i podaj tylko UUID ścieżek, które chcesz
wycofać z tej publikacji. Możesz wycofać pojedynczy język lub pojedyncze
nagranie. Sprawdź listę wyników i `after_visible = f` dla każdej wybranej
ścieżki, po czym wykonaj `COMMIT;`. Przy rozbieżności wykonaj `ROLLBACK;`.
Sprawdź, że wycofane ścieżki zniknęły z API, a pozostałe nadal mają
widoczność odnotowaną przed wycofaniem. Ponowienie zwraca `f → f`.

### Checklista odbioru 19.10

Wyniki wykonanego odbioru zapisano w [raporcie MVP](MVP_ACCEPTANCE.md#wcześniejsze-odbiory-na-qnap). Poniższe kroki można powtórzyć przy kolejnej zmianie publikacji.

- [ ] Właściciel porównał recytację z tekstami PL/EN. Ścieżki z istotną rozbieżnością są prywatne.
- [ ] SQL i publiczne API potwierdzają widoczność wybranych ścieżek, `DRAFT`, offset 0, brak czasów i zachowanie danych tłumaczy.
- [ ] Na komputerze i telefonie widać komunikat „Synchronizacja orientacyjna”, a kolejne wersy podświetlają się i przewijają automatycznie.
- [ ] Podświetlenie zatrzymuje się podczas pauzy i aktualizuje po wznowieniu oraz po przewinięciu nagrania w obie strony.
- [ ] Przełączenie PL/EN oraz wyłączenie i ponowne włączenie napisów zachowują pozycję odtwarzania. Dane tłumacza odpowiadają wybranej ścieżce.
- [ ] Prufrock i Okulary zachowują dotychczasowe napisy. Ścieżki z dokładnymi czasami podświetlają się zgodnie z zapisanymi znacznikami.
