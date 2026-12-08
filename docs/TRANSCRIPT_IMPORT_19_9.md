# Etap 19.9 - import tekstów i tłumaczeń PL/EN na QNAP

Backend etapu 19.9 wdrożono na QNAP. Dry-run zakończył się błędem odczytu
manifestu. Import i odbiór czekają na ponowienie dry-run po aktualizacji
backendu do etapu 19.9.1. Synchronizacja i publikacja należą do etapu 19.10.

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
LC_ALL=C sort -o "$baseline" "$baseline" || exit 1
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
samego pliku przez ścieżkę działał. Wynik poprawki na QNAP potwierdzi
ponowny dry-run u właściciela.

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
       m.publication_status, EXISTS (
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

Porównaj stan wcześniejszych napisów i nagrań. Pusty wynik `comm` oznacza,
że wszystkie wcześniejsze wpisy, wraz z czasami, offsetami, widocznością
i statusem, nadal odpowiadają stanowi przed importem.

```sh
after="backups/poetryapp-19.9-after-$stamp.txt"
snapshot_19_9 > "$after" || exit 1
LC_ALL=C sort -o "$after" "$after" || exit 1
LC_ALL=C comm -23 "$baseline" "$after"
```

Sprawdź odpowiedzi `GET /api/v1/media/{uuid}/transcripts` oraz
`GET /api/v1/media/{uuid}/transcript`. Dla opublikowanego nagrania bez
wcześniejszych publicznych ścieżek lista zwraca `[]`, a pojedyncza ścieżka
zwraca 404. Na stronie Prufrocka i Okularów sprawdź dotychczasowe napisy,
przełączanie dostępnych języków, pauzę i przewijanie. Sprawdź również,
czy zarchiwizowane interpretacje nadal są niedostępne publicznie.

## Checklista odbioru

- [ ] Kopia PostgreSQL przechodzi sprawdzenie spisu archiwum. Zapisano stan przed importem.
- [ ] Backend korzysta z zatwierdzonego obrazu, a dry-run pokazuje oczekiwane pary PL/EN.
- [ ] Pierwszy pełny import dodał 14 prywatnych szkiców dla 7 nagrań. SQL potwierdza 7 PL, 7 EN, offset 0 i brak czasów.
- [ ] Suma nowych segmentów zgadza się z materiałem na QNAP (241 PL, 242 EN, 483 łącznie).
- [ ] Porównano tłumaczy, układ zwrotek i liczbę segmentów z materiałem źródłowym.
- [ ] Powtórzenie importu daje 14 wyników `UNCHANGED` i 0 `APPLIED`.
- [ ] Porównanie stanu bazy potwierdza zachowanie wcześniejszych nagrań, ścieżek i czasów.
- [ ] Oba endpointy pomijają nowe szkice. Prufrock, Okulary i dotychczasowe PL/EN działają na telefonie i komputerze.
- [ ] MP3, MP4 i YouTube odtwarzają się, a katalog publiczny nadal ukrywa archiwum.

## Etap 19.10

Odsłuch i porównanie tekstów z nagraniami poprzedzą przypisanie zweryfikowanych
czasów dla PL i EN oraz kontrolowaną publikację. W projekcie prezentacji trzeba
rozróżnić tekst do czytania bez synchronizacji, napisy z czasami sprawdzonymi
w odsłuchu oraz dotychczasową synchronizację orientacyjną.
