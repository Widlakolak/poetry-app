# Roadmapa Poetry App

Demonstracyjne MVP działa na QNAP. Publikację napisów odebrano w etapie 19.10.
Końcowy odbiór etapu 19.11 pozostaje otwarty.

## Etap 19.6 - odtwarzacz i napisy

Etap wdrożony i odebrany na QNAP.

- Przeniesienie przewijanego tekstu nad kontrolki odtwarzania audio.
- Dostosowanie typografii i odstępów na telefonie.
- Zachowanie przełącznika napisów, wyboru PL/EN i synchronizacji.
- Sprawdzenie działania MP3, MP4 i YouTube po zmianach.

[Zakres prac i odbioru](docs/PRODUCT_BACKLOG.md#etap-196---odebrany-na-qnap)

## Etap 19.7 - portrety poetów i wykonawców

Etap wdrożony i odebrany na QNAP. Potwierdzono portrety na ekranie
głównym i profilach, proporcje, ikony zastępcze, responsywność, przewijanie
kafelków oraz działanie dotychczasowych nagrań i napisów. Zaimportowano
portret Mirona Białoszewskiego. [Instrukcja portretów](docs/CREATOR_PORTRAITS.md)

## Etap 19.8 - aktualizacja katalogu

Wdrożono i odebrano na QNAP. Potwierdzono 12 z 12 testów importu i 9 z 9
testów po archiwizacji, sześć filmów i dziesięć portretów. Po archiwizacji
pozostało 12 publicznych nagrań i 5 zarchiwizowanych. Wśród publicznych jest
jedna wersja słuchowiska Broniewskiego. Wycofano interpretacje
Piotra Natera i Niny Brown.
[Procedura aktualizacji katalogu](docs/CATALOG_IMPORT_19_8.md)

## Etap 19.8.1 - nawigacja i treści katalogowe

Wdrożono i odebrano na QNAP. Wszystkie 20 testów odbioru zakończyło się pozytywnie.

- Bezpośrednie przejścia między profilami, utworami i odtwarzaczami interpretacji.
- Biografie i opisy z API, wspólne komunikaty dla brakujących treści.
- Trwałe slugi nagrań i zgodność zapisanych wcześniej adresów UUID.
- Przygotowanie przeniesienia pozostałych materiałów redakcyjnych do bazy.

[Instrukcja wdrożenia i odbioru](docs/CATALOG_NAVIGATION_19_8_1.md)

## Etap 19.9 - import tekstów i tłumaczeń

Etapy 19.9 i 19.9.1 wdrożono i odebrano na QNAP. Tryb zgodnego odczytu
umożliwił import 14 prywatnych ścieżek `DRAFT` dla 7 nagrań
(241 segmentów PL, 242 EN, 483 łącznie). Offsety wynoszą 0, a segmenty
są bez czasów. Ponowny import zwrócił 14 `UNCHANGED`, bez konfliktów
i błędów. Porównanie snapshotów potwierdziło zachowanie wcześniejszych
rekordów, a publiczne API pomijało szkice.
[Wyniki i instrukcja importu](docs/TRANSCRIPT_IMPORT_19_9.md)

## Etap 19.10 - orientacyjna synchronizacja i publikacja napisów PL/EN

Na QNAP opublikowano i odebrano wszystkie 14 nowych ścieżek PL/EN.
Wyniki odbioru to 14/14 testów ścieżek i 12/12 testów funkcjonalnych,
łącznie 26/26.

- Odsłuch kontrolny i porównanie przygotowanych tekstów oraz tłumaczeń z nagraniami.
- Publikacja zaakceptowanych ścieżek PL/EN ze statusem `DRAFT`.
- Oznaczenie synchronizacji orientacyjnej, podświetlanie i automatyczne przewijanie wersów.
- Sprawdzenie odtwarzania i napisów na komputerze i telefonie.

[Procedura publikacji i odbioru](docs/TRANSCRIPT_IMPORT_19_9.md#etap-1910---orientacyjna-synchronizacja-i-publikacja-napisów-plen)

## Etap 19.11 - końcowy odbiór MVP

Przegląd techniczny jest zakończony. Do końcowego odbioru pozostało
sprawdzenie katalogu, odtwarzania i napisów na komputerze i telefonie.
[Raport i checklista](docs/MVP_ACCEPTANCE.md)

## Dalszy rozwój

### Etap 20 - globalny miniodtwarzacz

Etap po MVP, do realizacji po uzyskaniu finansowania. Nie należy do zakresu
obecnego MVP. Przygotowanie plików audio na potrzeby przyszłego odtwarzacza
nie oznacza rozpoczęcia implementacji.

- Pierwsze kliknięcie utworu uruchamia audio bez opuszczania bieżącego ekranu.
- Pasek odtwarzacza na dole aplikacji pozostaje dostępny podczas nawigacji
  między podstronami, bez zatrzymywania nagrania ani utraty pozycji.
- Ponowne kliknięcie odtwarzanego utworu lub paska otwiera pełny widok
  nagrania z dostępnym wideo i napisami, zachowując pozycję odtwarzania.
- Pasek umożliwia pauzę i wznowienie. Napisy PL/EN przełączane jak obecnie.
- Przygotowanie wersji audio dla dostarczonych nagrań wideo, jeśli potrzebne.

### Etap 20.1 - precyzyjna synchronizacja napisów PL/EN

Etap poza obecnym MVP, do realizacji po uzyskaniu finansowania.

- Rozpoznawanie mowy i wyznaczanie czasów wypowiadanych słów.
- Porównanie dostarczonych tekstów z faktyczną recytacją.
- Dopasowanie polskich tekstów do nagrań.
- Dopasowanie angielskich tłumaczeń do odpowiadających fragmentów recytacji.
- Obsługa tłumaczeń o różnej liczbie wersów.
- Dokładne znaczniki początku i końca segmentów.
- Ręczna weryfikacja i korekta synchronizacji.
- Kontrolowana publikacja zweryfikowanych ścieżek.
- Przyszła edycja znaczników czasu z poziomu panelu administratora.

### Etap 21 - kolekcje i nastroje

- Kolekcje poezji według epok, krajów i tematyki.
- Wybór utworów według nastroju.
- Przypisywanie utworów do kolekcji i kategorii; obsługa w panelu administracyjnym w etapie 25.

Przykładowe kolekcje: poezja polska XX wieku, poezja amerykańska,
poezja współczesna, romantyzm, odrodzenie.

Przykładowe nastroje: zakochanie, samotność, tęsknota, strata bliskiej
osoby, zachwyt nad światem, lęk przed przemijaniem.

### Etap 22 - rozbudowa edukacji

- Podział obecnych kategorii edukacyjnych na polecane wiersze,
  opracowania, biogramy poetów i podcasty.
- Powiązanie materiałów z utworami, twórcami i poziomem edukacyjnym.
- Zarządzanie treściami z panelu administracyjnego w etapie 25.

### Etap 23 - ulubione

- Zapisywanie i usuwanie ulubionych utworów.
- Wyświetlanie zapisanych pozycji w zakładce Ulubione.

### Etap 23.1 - automatyczne dodawanie i podmiana portretów

Etap po MVP, do realizacji w uzgodnionym terminie, niezależnie od panelu
administracyjnego. Można go wykonać wcześniej, jeśli pojawi się potrzeba.

- Dodawanie i podmiana portretów przez skopiowanie pliku WebP do
  `prepared/portraits/` lub `prepared/artist-portraits/` na QNAP.
- Automatyczne wykrywanie nowych i zmienionych plików przez backend
  (np. cykliczne sprawdzanie katalogów przez Spring `@Scheduled`).
- Przypisanie pliku do twórcy na podstawie jednoznacznego mapowania na UUID.
- Sprawdzanie kompletności pliku, formatu, rozmiaru i sumy SHA-256.
  Niepoprawny plik lub niejednoznaczne przypisanie pozostawia dotychczasowy portret.
- Zapis pliku przed aktualizacją przypisania w bazie, bez ponownego
  importowania niezmienionych plików. Zachowanie poprzednich portretów
  i możliwości powrotu do wcześniejszego zdjęcia.
- Widoczność nowego portretu na stronie bez ręcznych poleceń SQL,
  ponownego wdrożenia ani restartu aplikacji po każdej zmianie.
- Wspólny mechanizm zapisu portretów do wykorzystania w panelu
  administracyjnym w etapie 25.

[Zakres i checklista](docs/PRODUCT_BACKLOG.md#portrety---etap-231)

### Etap 24 - interfejs PL/EN

- Polski i angielski interfejs, w tym menu, przyciski i komunikaty.
- Wersje językowe tytułów, opisów, biogramów i tekstów.
- Niezależny wybór języka interfejsu i napisów.
- Zapamiętanie wybranego języka.

### Etap 25 - CMS i proces publikacji

- Logowanie do panelu administracyjnego.
- Dodawanie, edycja i usuwanie nagrań, utworów, poetów i wykonawców.
- Zarządzanie biogramami, portretami, opisami, kontekstem, opracowaniami,
  komentarzami do nagrań i źródłami.
- Edycja powiązań nagrań z twórcami i utworami oraz świadoma zmiana sluga
  z przekierowaniem wcześniejszego adresu.
- Edycja tekstów, tłumaczeń i znaczników czasu napisów z podglądem nagrania.
- Zarządzanie kolekcjami i kategoriami edukacyjnymi bez zmian kodu aplikacji.

## Uwagi do rozwoju

Kolekcje i kategorie nastrojów wymagają odpowiedniej liczby utworów
w katalogu. Zmiany wprowadzane są etapami i sprawdzane na telefonie
oraz komputerze przed wdrożeniem.

[Rejestr uwag do MVP](docs/PRODUCT_BACKLOG.md) · [README](README.md)
