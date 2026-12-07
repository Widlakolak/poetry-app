# Etap 19.8.1 - nawigacja i treści katalogowe

Profile poetów prowadzą do opisów utworów, ich dostępnych interpretacji
i wykonawców. Na profilach wykonawców każde nagranie ma własny odnośnik
„Odtwórz nagranie” i typ nagrania. Jeśli zapisano czas lub powiązania
z autorami i utworami, profil je wyświetla. Strona nagrania pokazuje
osobne odnośniki do twórców i utworów. Otwiera odtwarzacz bez automatycznego startu.

Biografie i opisy pochodzą z `creator.biography` i `literary_work.summary`.
Dla wartości pustej lub złożonej z białych znaków aplikacja pokazuje
komunikat interfejsu. Kontekst, komentarze do nagrań i źródła z
`editorialContent.ts` są nadal widoczne na przypisanych stronach.

## Adresy i migracja

- `/nagrania/{slug}` to publiczny adres, np. `/nagrania/nie-glaskalo-nas-zycie-po-glowie`.
  Po otwarciu publicznego adresu UUID aplikacja pobiera jego slug i zastępuje
  adres w historii przeglądarki. Zachowuje parametry i fragment adresu.
- Flyway V9 nadaje nagraniom unikalne slugi ASCII do 200 znaków. W razie
  kolizji pierwszeństwo mają publiczne nagrania, od najwcześniej utworzonych.
  Kolejna interpretacja dostaje dopisek z nazwą wykonawcy, jeśli jest znana,
  a w razie potrzeby numer. Import wybiera slug w transakcji i zachowuje go
  podczas ponownego importu i po zmianie tytułu.
- `GET /api/v1/media/by-slug/{slug}` i dotychczasowy
  `GET /api/v1/media/{uuid}` zwracają metadane publicznego nagrania, w tym
  `id` i `slug`. `GET /api/v1/media/{uuid}/relations` zwraca potwierdzonych
  autorów, wykonawców i opublikowane utwory. Powiązania na stronach profili
  i utworów pochodzą z dotychczasowych endpointów katalogowych.
- UUID pozostaje kluczem rekordu i identyfikatorem w adresach API streamingu
  oraz napisów. Nagranie zarchiwizowane daje 404 dla obu metod odczytu
  i dla powiązań, streamingu i napisów.

## Weryfikacja przed wdrożeniem

```sh
(cd backend && ./gradlew test)
(cd frontend && npm install && npm run build)
(cd frontend && npx playwright install chromium && npm run test:browser)
docker compose --env-file .env.example -f compose.yaml config --quiet
```

Testy przeglądarkowe uruchamiają build z lokalnym serwerem Vite i
odpowiedziami testowymi API. Można wskazać zainstalowany Chromium przez
`PLAYWRIGHT_CHROMIUM_EXECUTABLE`. Test YouTube korzysta z testowej
odpowiedzi IFrame API, a odbiór rzeczywistego filmu odbywa się na QNAP.

## Wdrożenie na QNAP

Po przejściu CI, zatwierdzeniu i scaleniu PR zaczekaj na publikację obu
obrazów w GHCR. W istniejącym `.env` ustaw wspólny `IMAGE_TAG=sha-...`
z publikacji po scaleniu. Użyj aktywnego pliku Compose. Etap korzysta
z dotychczasowych reguł Nginx i Cloudflare, w tym przekazywania ścieżek
aplikacji do frontendu. Wdrożenie polega na aktualizacji obrazów i
migracji V9, bez ponownego importu nagrań i portretów.

```sh
cd /share/CACHEDEV1_DATA/Container/poetryapp || exit 1
compose() { docker compose --env-file .env -f compose.yaml "$@"; }

compose config --quiet || exit 1
backup="poetryapp-before-v9-$(date +%Y%m%d-%H%M%S).dump"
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

Poczekaj na gotowość backendu. Najpierw potwierdź wersję `9` z
`success = t` oraz odpowiedź z publicznym rekordem Makbeta, następnie
uruchom nowy frontend.

```sh
compose exec -T poetryapp-postgres sh -c \
  'exec psql -X -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"' <<'SQL'
SELECT version, success FROM flyway_schema_history WHERE version = '9';
SQL
curl -fsS 'https://workdone.qzz.io/api/v1/media/by-slug/makbet-fragmenty' || exit 1

compose up -d --no-deps poetryapp-frontend || exit 1
compose ps
```

Jeśli trzeba wycofać wyłącznie interfejs, poprzedni frontend działa z API
V9 dzięki zgodności adresów UUID. Pełne wycofanie do V8 wymaga
zaplanowania przywrócenia kopii sprzed aktualizacji z uwzględnieniem
ewentualnego zapisu nowych danych po jej wykonaniu.

## Checklista odbioru

- [ ] Otwórz `/artysci/janusz-r-nowicki`. Przy „Makbet (fragmenty)”
      sprawdź autora, typ, ewentualny czas, „O utworze” i „Odtwórz nagranie”.
      Sprawdź odnośniki do `/poeci/william-shakespeare`,
      `/utwory/makbet-fragmenty` i konkretnego odtwarzacza.
- [ ] Z profilu Shakespeare'a otwórz opis i odtwarzacz Makbeta. Na utworze
      z kilkoma interpretacjami wybierz każdą z nich osobno. Sprawdź link
      powrotny do poety i właściwego wykonawcy.
- [ ] Otwórz `/nagrania/e50069fa-a6ae-4605-9680-17a6cf0883f4`.
      Sprawdź przekierowanie, odświeżenie, przycisk Wstecz i bezpośrednie
      wejście na przekierowany adres. Sprawdź slugi w Bibliotece,
      Szukaj, rekomendacjach i Edukacji.
- [ ] Otwórz `/nagrania/nie-glaskalo-nas-zycie-po-glowie`. Kliknij osobno
      Marię i Jana Peszków i sprawdź odnośnik do tego samego słuchowiska
      z obu profili.
- [ ] Sprawdź nagranie bez wykonawcy i nagranie z wykonawcą „Nieznany”.
      W drugim przypadku wyświetla się nazwa bez odnośnika do profilu.
- [ ] Porównaj profile z biografią i bez biografii oraz utwory z opisem
      i bez opisu. Sprawdź źródła i kontekst na stronach Białoszewskiego,
      „Odczepić się” i „Siódma, ósma”.
- [ ] Sprawdź brak nagrań Piotra Natera i Niny Brown w publicznych
      powiązaniach. Zapisany adres UUID i slug zarchiwizowanego nagrania
      powinny pokazywać brak nagrania.
- [ ] Odtwórz lokalne MP3, MP4 i nagranie YouTube. Sprawdź pauzę,
      przewijanie, zmianę PL/EN i podświetlanie wersów na nagraniu
      z napisami. W razie błędu pobierania powiązań odtwarzacz nadal działa.
- [ ] Na telefonie (od 320 px) i komputerze sprawdź długie nazwy, portrety,
      obsługę dotykową, Tab i Enter oraz widoczność fokusu.

## Przeniesienie pozostałych treści do bazy

1. Zinwentaryzować treści i źródła z `editorialContent.ts`. Połączyć je
   z istniejącymi twórcami i utworami po potwierdzonych identyfikatorach.
   Lata życia, wprowadzenie do twórczości, kontekst, opis wydawniczy
   nagrania i bibliografia mają odrębne miejsca na stronach.
2. Zachować obecne pola biografii, portretu i opisu. Dodać do modelu
   redakcyjnego kontekst, opracowania, komentarze do nagrań i posortowane
   źródła z etykietą oraz adresem. Przenieść treści bez nadpisywania
   uzupełnionych opisów. Teksty i tłumaczenia rozwijać w dotychczasowym
   modelu ścieżek PL/EN.
3. Udostępnić opublikowane treści w API tych samych profili, utworów
   i nagrań. Porównać tekst, przypisania i źródła przed przełączeniem
   istniejących sekcji z `editorialContent.ts` na API.
4. W panelu administratora w etapie 25 dodać edycję treści, portretów i
   powiązań oraz osobne pole sluga. Ręczna zmiana sluga wymaga walidacji
   formatu i unikalności. Przy zmianie zapisać stary slug dla przekierowań
   do aktualnego adresu i utrzymać obsługę adresów UUID.
