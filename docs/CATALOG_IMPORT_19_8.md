# Etap 19.8 - aktualizacja katalogu na QNAP

Etap wdrożono i odebrano na QNAP. Pozytywny wynik uzyskano w 12 z 12
testów importu i 9 z 9 testów po archiwizacji. Przygotowane pliki są
w `prepared/`, a magazyn publikowanych nagrań i portretów to `media/`.

## 1. Kopia, obrazy i migracja

Połącz się przez SSH z kontem, którego używasz do obsługi Docker na QNAP.

```sh
ssh LOGIN@ADRES_QNAP
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
compose() { docker compose --env-file .env -f compose.yaml "$@"; }

compose config --quiet || exit 1
backup="poetryapp-before-v8-$(date +%Y%m%d-%H%M%S).dump"
(
  umask 077
  compose exec -T poetryapp-postgres sh -c \
    'exec pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$backup"
) || exit 1
compose exec -T poetryapp-postgres pg_restore -l < "$backup" >/dev/null || exit 1
```

W `.env` ustaw `IMAGE_TAG=sha-…` ze wspólnej publikacji backendu i frontendu
powiązanej z commitem po scaleniu. Użyj aktywnego pliku Compose z instalacji.

```sh
compose config --quiet || exit 1
compose pull poetryapp-backend poetryapp-frontend || exit 1
compose up -d --no-deps poetryapp-backend || exit 1
compose logs --tail=80 poetryapp-backend
```

Po starcie backendu sprawdź migrację i dostępność API. Oczekiwany wynik
zapytania to jeden wiersz z wersją `8` i wynikiem `t`.

```sh
psql_app() {
  compose exec -T poetryapp-postgres sh -c \
    'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" "$@"' sh "$@"
}
psql_app -c "SELECT version, description, success FROM flyway_schema_history WHERE version = '8';"
curl -fsS 'https://workdone.qzz.io/api/v1/media?size=1' || exit 1
compose up -d --no-deps poetryapp-frontend || exit 1
compose ps
```

V8 zmienia dozwolone statusy i dodaje blokadę operacji katalogowych.
Samo wdrożenie nie wycofuje żadnego nagrania.

## 2. Materiały i manifest

Spisz przygotowane pliki z ich istniejącymi nazwami.

```sh
find prepared/video prepared/audio prepared/portraits prepared/artist-portraits \
  prepared/transcripts prepared/metadata -type f -print
```

Porównaj roboczy `prepared/metadata/poetryapp-manifest-materialow.json`
z [manifestem etapu](poetryapp-catalog-19.8.json). Manifest etapu ma
wersjonowany schemat przeznaczony dla importera. Roboczy plik służy do
sprawdzenia ścieżek i danych. Zapisz kopię manifestu etapu z commita po
scaleniu. Ustaw `merge_sha` na pełny SHA tego commita.

```sh
merge_sha='WPISZ_PELNY_SHA_COMMITA_PO_SCALENIU'
manifest='metadata/poetryapp-catalog-19.8.json'
if [ ! -f "prepared/$manifest" ]; then
  curl -fsS "https://raw.githubusercontent.com/Widlakolak/poetry-app/$merge_sha/docs/poetryapp-catalog-19.8.json" \
    -o "prepared/$manifest.tmp" &&
    mv "prepared/$manifest.tmp" "prepared/$manifest" || exit 1
fi
```

Zachowaj JSON w UTF-8. Ścieżki są względem `prepared/`, z uwzględnieniem
wielkości liter i znaków Unicode. Pliki źródłowe i ich bezpośrednie
katalogi muszą być dostępne bez dowiązań symbolicznych i czytelne dla
użytkownika backendu. `media/` musi być dla niego zapisywalny. Utrzymuj
zestaw źródeł bez zmian i nie uruchamiaj starszego importera plikowego
równolegle z tą operacją.

Zapis `confirmed: true` wymaga potwierdzonego tytułu, autora, co najmniej
jednego wykonawcy i dodatniego `durationMs`. `author`, `artists[]` i
`portraits[].creator` odwołują się do osób przez `name` i opcjonalne `id`.
Importer wykorzystuje jednoznaczne, zgodne nazwiska. Przy kilku trafieniach
sprawdź tożsamość w raporcie i dopisz właściwe `id` oraz nazwę z bazy.
Do potwierdzenia tożsamości nagrania służy SHA-256. Opcjonalne
`existingMediaId` wskazuje sprawdzony rekord, np. starszy wpis bez SHA-256.
Importer porówna bajty przechowywanego nagrania z materiałem źródłowym.

## 3. Inwentaryzacja i dry-run

```sh
catalog() {
  catalog_mode=$1
  shift
  compose run --rm --no-deps -T \
    -v "$PWD/prepared:/data/prepared:ro" poetryapp-backend \
    --spring.main.web-application-type=none \
    --spring.flyway.enabled=false \
    --spring.datasource.hikari.maximum-pool-size=2 \
    "--app.catalog.manifest=$manifest" \
    "--app.catalog.mode=$catalog_mode" "$@" </dev/null
}

catalog preview > catalog-19.8-preview.log 2>&1
catalog_result=$?
cat catalog-19.8-preview.log
printf 'Kod zakończenia: %s\n' "$catalog_result"
```

`INVENTORY` pokazuje UUID, tytuł, źródło, czas, SHA-256, twórców i utwory
dla możliwych dopasowań. `PLAN` pokazuje przewidywane zapisy. Wiersze
`DEFERRED` wskazują materiały odłożone lub portrety czekające na twórcę.
`ERROR` daje kod zakończenia różny od zera. Sprawdź każdy problem,
a potem popraw manifest, dostarcz materiał albo odłóż konkretny wpis
przez `confirmed: false`. Pozostałe poprawne wpisy są przetwarzane.
Próba nie zmienia bazy ani magazynu, a blok `ARCHIVE` jedynie opisuje
nagrania powiązane z zatwierdzonymi UUID wykonawców.

- **Sen** i **Autoportret radosny**. Porównaj wskazane rekordy, stare nazwy
  i nagrania po odsłuchu. W tym imporcie służą do inwentaryzacji.
- **Odczepić się**. Porównaj SHA-256 materiału z raportem dla dawnego wpisu
  `02 Track 02` i zachowaj dotychczasowy UUID, jeśli zawartość jest identyczna.
  Wpis jest odłożony do potwierdzenia danych tego pliku, w szczególności
  wykonawcy. Jeśli plik okaże się kopią, pozostaw istniejący wpis do czasu
  uzupełnienia danych.
  [Identyfikacja dawnego wpisu](https://github.com/Widlakolak/poetry-app/blob/85710b2449919f608dfdef740a593a31a941deb8/README.md#stage-10-first-verified-poet-and-work-detail-pages-frontend-only)
- **BRONIEWSKI CD.mp3**. Zbliżony czas do `Broniewski - słuchowisko.mp4`
  stanowi wskazówkę do odsłuchu i sprawdzenia obsady, początku, końca i cięć.
  Po odsłuchu ustal, które wydanie ma być publiczne. Można zachować istniejące
  MP3 z jego UUID, tekstami i powiązaniami, a do prezentacji wybrać wideo.
  Jeśli MP4 ma być opublikowane jako oddzielne nagranie, po ocenie wszystkich
  wskazanych kandydatów ustaw dla tego wiersza `"allowNewVersion": true`.
  Raportowane trafienie po czasie bez zgodnego tytułu także wymaga ręcznego
  odsłuchu przed zatwierdzeniem.
- **Portrety**. Manifest zawiera pięciu poetów i pięciu wykonawców.
  Istniejący portret Mirona Białoszewskiego pozostaje przy
  `6ba9ae2d-9105-44b0-8262-c9fd7a9711ba`. Portrety Marii i Jana Peszków
  można dopisać po przygotowaniu zdjęć. W przypadku innego portretu już
  w bazie obowiązuje dotychczasowe przypisanie.

## 4. Import nagrań i portretów

Po zatwierdzeniu raportu uruchom import. Jeden kontener obsłuży nagrania,
a następnie portrety, również dla dodanych właśnie osób. W razie potrzeby
`catalog portraits` pozwala powtórzyć samo przypisanie portretów.

```sh
catalog import > catalog-19.8-import.log 2>&1
catalog_result=$?
cat catalog-19.8-import.log
printf 'Kod zakończenia: %s\n' "$catalog_result"
```

Każde nagranie ma osobną transakcję. Przy błędzie sprawdź w raporcie wpisy
`APPLIED` i `ERROR`. Po poprawkach ponów polecenie z tym samym manifestem.
Suma SHA-256 pozwala ponownie wykorzystać rekord i plik. Jeśli proces
przerwie się między zapisem kompletnego pliku a zatwierdzeniem transakcji,
powtórka porówna bajty gotowego pliku i dokończy zapis. Brak lub błąd
portretu nie wstrzymuje poprawnego nagrania. Pliki MP3 przygotowane dla
filmów i 14 tekstów TXT na etapy 19.9-19.10 pozostają w `prepared/`.

Przed wycofaniem sprawdź odtwarzanie nowych nagrań według checklisty.
Ustaw zmienną `recording` na UUID wybranego nowego nagrania z raportu.

```sh
recording='WPISZ_UUID_NAGRANIA_Z_RAPORTU'
curl -sS -o /dev/null -D - -H 'Range: bytes=0-1023' \
  "https://workdone.qzz.io/api/v1/media/$recording/stream"
```

Oczekiwane są HTTP 206, `Content-Range` i `Content-Type: video/mp4`
dla wideo. Otwórz też `/nagrania/UUID` i sprawdź odtwarzanie, pauzę
i przewijanie, w tym słuchowisko na różnych pozycjach.

## 5. Kontrolowane wycofanie

Wykonaj po potwierdzeniu, że materiały zastępcze są gotowe. Blok
`ARCHIVE` z próby podaje dokładne UUID, tytuły, statusy i twórców.
Jeśli od tego czasu zmieniły się powiązania, uruchom `catalog archive-preview`
po aktualny raport. Po sprawdzeniu pozycji `archive` użyj wartości
`approval=` z zatwierdzonego raportu.

```sh
archive_approval='WPISZ_ZATWIERDZONA_WARTOSC_APPROVAL'
catalog archive "--app.catalog.archive-approval=$archive_approval" \
  > catalog-19.8-archive.log 2>&1
catalog_result=$?
cat catalog-19.8-archive.log
printf 'Kod zakończenia: %s\n' "$catalog_result"
```

Zmiana dotyczy opublikowanych nagrań z rolą `ARTIST` Piotra Natera
lub Niny Brown. Współudział innego wykonawcy blokuje operację do osobnej
decyzji. Importer porównuje aktualny plan z zatwierdzonym raportem.
Nagrania, pliki, utwory, napisy i powiązania pozostają w bazie i magazynie.
Przed ewentualnym przywróceniem publikacji sprawdź źródło i napisy.
Ustaw `archived_uuid` na zatwierdzony UUID nagrania z zapisanego raportu.

```sh
archived_uuid='WPISZ_ZATWIERDZONY_UUID_Z_RAPORTU'
psql_app -v "restore_id=$archived_uuid" <<'SQL'
UPDATE media_item
SET publication_status = 'PUBLISHED'
WHERE id = :'restore_id'::uuid AND publication_status = 'ARCHIVED'
  AND published_at IS NOT NULL
RETURNING id, title, publication_status;
SQL
```

## Checklista odbioru

- [ ] Kopia PostgreSQL daje się odczytać, aplikacja działa na obu nowych
      obrazach, Flyway potwierdza V8.
- [ ] Raport zawiera inwentaryzację czterech istniejących materiałów.
      Decyzja o wydaniach słuchowiska jest zapisana, a „Odczepić się” ma
      potwierdzone dopasowanie lub pozostaje odłożone.
- [ ] Zatwierdzone filmy pojawiają się w Bibliotece i wyszukiwarce, po jednym
      nagraniu na publikowany plik. Oba profile Peszków prowadzą do
      tego samego nagrania słuchowiska. Wykonawcy mają pełne nazwiska.
- [ ] Odtwarzanie, przewijanie i HTTP Range działają dla nowych filmów
      i istniejącego lokalnego MP3. Wybór języka napisów nadal działa
      dla nagrań z dostępnymi ścieżkami. Nowe słuchowisko nie ma
      przypisanego tekstu pojedynczego wiersza.
- [ ] Portrety są widoczne na stronie głównej i profilach na komputerze
      i telefonie. Profile bez zdjęcia pokazują odpowiednią ikonę.
- [ ] Po zatwierdzonym wycofaniu sprawdź Bibliotekę, Szukaj, stronę główną
      z Wierszem na dziś i rekomendacjami, profile, strony utworów oraz
      publiczne API. Utwory i inne interpretacje nadal są widoczne.
- [ ] Zapisany wcześniej odnośnik `/nagrania/UUID` do wycofanego nagrania
      pokazuje brak nagrania. Jego publiczne API metadanych, `/stream`,
      `/transcript` i `/transcripts` odpowiadają 404. „Ulubione” w tym MVP
      jest stroną informacyjną, więc sprawdzenie wcześniejszego UUID
      wykonuje się przez bezpośredni adres.
