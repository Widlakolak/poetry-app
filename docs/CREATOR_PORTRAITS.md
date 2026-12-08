# Etap 19.7 - portrety twórców

Migracja Flyway V7 dodaje opcjonalne pole `creator.portrait_storage_key`.
Poeci i wykonawcy korzystają z tych samych rekordów i katalogu
`/data/media/portraits/` w istniejącym montowaniu `./media:/data/media:rw`.
Pliki pozostają na QNAP. Klucz pliku to suma SHA-256 jego zawartości z końcówką
`.webp`. Zmiana klucza rekordu pozwala podmienić zdjęcie w przyszłym panelu.

`GET /api/v1/creators` dodaje pole `portraitUrl` dla przypisanego portretu.
Adres ma postać `/api/v1/creators/{id}/portrait`. Zwraca `image/webp` albo
404 dla nieznanego UUID, pustego przypisania lub niedostępnego pliku.
Frontend pokazuje wtedy ikonę książki lub wykonawcy. Adres jest związany
z UUID twórcy, a odpowiedzi ze zdjęciem mają `Cache-Control: no-store`,
żeby nowy portret był widoczny po podmianie.

## Wdrożenie na QNAP

Po przeglądzie i scaleniu PR sprawdź, czy akcja **Publish Docker images**
opublikowała oba obrazy z właściwego commita. Jeżeli `.env` przypina
`IMAGE_TAG`, ustaw w tym pliku tag `sha-…` ze wspólnej publikacji.
Wykonaj kopię PostgreSQL przed pierwszym uruchomieniem backendu z V7.

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
compose() { docker compose --env-file .env -f compose.yaml "$@"; }
compose config --quiet || exit 1

backup="poetryapp-before-v7-$(date +%Y%m%d-%H%M%S).dump"
(
  umask 077
  compose exec -T poetryapp-postgres sh -c \
    'exec pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$backup"
) || exit 1
compose exec -T poetryapp-postgres pg_restore -l < "$backup" >/dev/null || exit 1

compose pull poetryapp-backend poetryapp-frontend || exit 1
compose up -d --no-deps poetryapp-backend || exit 1
compose logs --tail=80 poetryapp-backend
```

W logach potwierdź udaną migrację V7 i start backendu. Następnie sprawdź API
i uruchom frontend.

```sh
curl -fsS 'https://workdone.qzz.io/api/v1/creators?role=POET&size=1' || exit 1
compose up -d --no-deps poetryapp-frontend || exit 1
compose ps
```

Jeśli polecenia uruchamiasz w nowej sesji SSH, ponownie przejdź do katalogu
wdrożenia i zdefiniuj funkcję `compose` z pierwszego bloku.

## Przygotowanie listy importu

Na QNAP sprawdź obecność przygotowanych plików i odczytaj aktualny katalog.
Wyniki oznaczone `BRAK` pomiń. UUID potwierdź wraz z nazwą i rolą twórcy.
Przy braku twórcy lub niejednoznacznej tożsamości odłóż dany plik do
wyjaśnienia. Portrety Marii Peszek i Jana Peszka zostaną uzupełnione później.

```sh
for source in \
  portraits/kazimiera-illakowiczowna.webp \
  portraits/konstanty-ildefons-galczynski.webp \
  portraits/miron-bialoszewski.webp \
  portraits/william-shakespeare.webp \
  portraits/wladyslaw-broniewski.webp \
  portraits/zbigniew-herbert.webp \
  artist-portraits/modest-rucinski.webp \
  artist-portraits/labonarska.webp \
  artist-portraits/nowicki.webp \
  artist-portraits/rozniatowska.webp \
  artist-portraits/szymanczyk.webp
do
  if [ -f "prepared/$source" ] && [ ! -L "prepared/$source" ]; then
    printf 'OK   %s\n' "$source"
  else
    printf 'BRAK %s\n' "$source"
  fi
done

compose exec -T poetryapp-postgres sh -c \
  'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
SELECT c.id, c.display_name,
       string_agg(DISTINCT mc.credit_role, ', ' ORDER BY mc.credit_role) AS role,
       c.portrait_storage_key IS NOT NULL AS has_portrait
FROM creator c
LEFT JOIN media_credit mc ON mc.creator_id = c.id
GROUP BY c.id
ORDER BY c.display_name, c.id;
SQL
```

Zapisz listę w `prepared/portrait-import.tsv`, w UTF-8. Każdy wiersz ma trzy
kolumny oddzielone tabulatorem. Podaj potwierdzony UUID, dokładną wartość
`display_name` i ścieżkę pliku względem `prepared/`. Możesz powtórzyć
poniższe polecenie dla kolejnych sprawdzonych par. Wiersze rozpoczynające
się od `#` są komentarzami.

```sh
CREATOR_UUID='wpisz-potwierdzone-uuid'
CREATOR_NAME='wpisz-dokładne-display_name'
PORTRAIT_SOURCE='portraits/miron-bialoszewski.webp'
printf '%s\t%s\t%s\n' "$CREATOR_UUID" "$CREATOR_NAME" "$PORTRAIT_SOURCE" \
  >> prepared/portrait-import.tsv
```

Upewnij się, że plik TSV i portrety są czytelne dla użytkownika backendu
(UID 100, GID 101), a `./media` jest dla niego zapisywalny. Na QNAP
sprawdź też ACL poszczególnych katalogów.

## Próba i import

```sh
import_portraits() {
  compose run --rm --no-deps \
    -v "$PWD/prepared:/data/prepared:ro" poetryapp-backend \
    --spring.main.web-application-type=none \
    --app.portraits.import-manifest=/data/prepared/portrait-import.tsv \
    "--app.portraits.dry-run=$1"
}

import_portraits true
```

Próba sprawdza UUID, nazwę, ścieżkę, nagłówek WebP i rozmiar do 5 MiB.
Zgłasza powtórzone UUID, brakujące pliki, brakujące rekordy i konflikty
z istniejącymi przypisaniami. Skoryguj manifest lub odłóż problematyczne
wiersze i powtórz próbę. Po udanej próbie wykonaj import.

```sh
import_portraits false
```

Import zapisuje kompletny plik przed ustawieniem klucza w bazie. Każda
para jest przetwarzana oddzielnie. Pominięte wiersze są wypisane w logu,
a polecenie kończy się kodem błędu nawet wtedy, gdy pozostałe przypisania
się powiodły. Ponowne uruchomienie z tą samą listą wykorzysta istniejące
pliki o zgodnej sumie SHA-256. Jeżeli proces przerwie się po skopiowaniu
pliku, powtórka wykorzysta plik i dokończy przypisanie. Konflikt z innym
portretem pozostawia wcześniejsze przypisanie.

## Odbiór na komputerze i telefonie

1. Sprawdź kolejność na stronie głównej. Wiersz na dziś, Poeci, Artyści,
   Wybrane dla Ciebie.
2. Otwórz po jednym zaimportowanym portrecie poety i wykonawcy. Sprawdź oba
   kafle i oba profile, także po bezpośrednim odświeżeniu adresów. Kadry 4:5
   mają zachować proporcje twarzy. Oceń kadrowanie właściwych zdjęć.
3. Otwórz twórcę bez przypisania oraz zablokuj jeden adres portretu w
   narzędziach przeglądarki. Na kaflu i profilu ma się pojawić właściwa ikona.
4. Na telefonie (320-390 px) przewiń obie listy palcem. Na komputerze
   sprawdź strzałki, Tab, klawisze kierunkowe i Enter. Poziomo powinny
   przewijać się tylko listy. Sprawdź długie nazwiska i powiększenie 200%.
5. Sprawdź odpowiedzi API. Przypisany UUID powinien zwrócić HTTP 200
   i `Content-Type: image/webp`, a UUID bez portretu HTTP 404. W pierwszym
   poleceniu użyj potwierdzonego UUID, dla drugiego ustaw UUID bez zdjęcia.

   ```sh
   curl -sS -o /dev/null -D - "https://workdone.qzz.io/api/v1/creators/$CREATOR_UUID/portrait"
   curl -sS -o /dev/null -D - "https://workdone.qzz.io/api/v1/creators/$UUID_WITHOUT_PORTRAIT/portrait"
   ```

6. Otwórz Bibliotekę, wyszukaj twórcę i odtwórz dostępne nagranie.
   Potwierdź działanie powiązań na profilach i podstron utworów.
