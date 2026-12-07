# Roadmapa Poetry App

Demonstracyjne MVP działa na QNAP. Końcowy odbiór przewidziano w etapie
19.11 po imporcie tekstów i synchronizacji napisów.

## Etap 19.6 - odtwarzacz i napisy

- Przeniesienie przewijanego tekstu nad kontrolki odtwarzania audio.
- Dostosowanie typografii i odstępów na telefonie.
- Zachowanie przełącznika napisów, wyboru PL/EN i synchronizacji.
- Sprawdzenie działania MP3, MP4 i YouTube po zmianach.

Szczegóły: [plan najbliższych prac](docs/PRODUCT_BACKLOG.md#etap-196).

## Etap 19.7 - portrety poetów i wykonawców

Etap wdrożony i odebrany na QNAP. Potwierdzono portrety na ekranie
głównym i profilach, proporcje, ikony zastępcze, responsywność, przewijanie
kafelków oraz działanie dotychczasowych nagrań i napisów. Zaimportowano
portret Mirona Białoszewskiego. [Instrukcja portretów](docs/CREATOR_PORTRAITS.md)

## Etap 19.8 - aktualizacja katalogu

Wdrożono i odebrano na QNAP. Potwierdzono 12 z 12 testów importu i 9 z 9
testów po archiwizacji, sześć filmów, dziesięć portretów oraz jedną
publiczną wersję słuchowiska Broniewskiego. Wycofano interpretacje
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

Dry-run i import przygotowanych tekstów PL/EN jako prywatnych szkiców
z zachowaniem dotychczasowych ścieżek. Wdrożenie i odbiór na QNAP są
przed nami. [Instrukcja importu i odbioru](docs/TRANSCRIPT_IMPORT_19_9.md)

## Etap 19.10 - synchronizacja napisów

Odsłuch nagrań, sprawdzenie zgodności tekstu z nagraniem i weryfikacja
tłumaczeń. Niezależna synchronizacja czasowa ścieżek PL/EN i kontrolowana
publikacja po odbiorze. Rozróżnienie tekstu do czytania, napisów ze
zweryfikowanymi czasami i dotychczasowej synchronizacji orientacyjnej.

## Etap 19.11 - końcowy odbiór MVP

Odbiór katalogu, odtwarzania i napisów na komputerze i telefonie na QNAP.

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
