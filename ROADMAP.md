# Roadmapa Poetry App

## Status i zakres

Punktem wyjścia jest demonstracyjne MVP opisane w [README](README.md).
Poniższy plan dotyczy rozwoju produktu, nie potwierdza realizacji wymienionych
funkcji ani przyznania finansowania. Numeracja kontynuuje etapy repozytorium.
Kolejność prac po MVP wynika z zależności technicznych i może zostać
dostosowana do uzgodnionego zakresu finansowania. Realizacja wymaga odrębnej
akceptacji poszczególnych etapów.

Szczegółowe wymagania, decyzje zakresowe, plan etapu 19.6 i scenariusze
odbioru: [rejestr wymagań](docs/PRODUCT_BACKLOG.md).

## Etap 19.6 — opcjonalne dopracowanie demonstracji

**Status:** plan do odrębnej akceptacji; niezaimplementowany. Zakres ograniczony do istniejących
funkcji, bez zmian API, schematu bazy i infrastruktury.

- Umieszczenie przewijanego tekstu nad kontrolkami odtwarzania audio.
- Zachowanie przełącznika napisów i wyboru jednej ścieżki PL/EN.
- Dostosowanie typografii, odstępów i układu na telefonie.
- Zachowanie widocznego odtwarzacza MP4/YouTube oraz dostępności tekstu.
- Uzupełnianie katalogu wyłącznie dostarczonymi i zweryfikowanymi materiałami,
  po potwierdzeniu praw do publikacji (prace redakcyjne, niezależne od zmian UI).

Odbiór: odtwarzanie, pauza, przewijanie, zmiana języka i wyłączenie napisów
działają jak dotychczas; brak regresji w widokach bez tekstu lub bez źródła.
Sprawdzić MP3, MP4 i YouTube, ekran mobilny i desktop. Nie zmieniać sposobu
nawigacji ani nie dodawać pozorowanych funkcji. Szczegółowa checklista:
[plan implementacji 19.6](docs/PRODUCT_BACKLOG.md#etap-196--plan-implementacji).

## Zakres rozwoju po pozyskaniu finansowania

| Etap | Zakres | Priorytet | Zależności |
| --- | --- | --- | --- |
| 20 | Interfejs PL/EN | Podstawowy | MVP |
| 21 | CMS i proces publikacji | Podstawowy | MVP, model treści i praw |
| 22 | Odtwarzacz i dostęp do szczegółów | Wysoki | MVP, dostępne źródła audio |
| 23 | Kolekcje redakcyjne i nastroje | Wysoki | CMS, katalog i klasyfikacja |
| 24 | Rozbudowa edukacji | Wysoki | CMS, materiały edukacyjne |
| 25 | Ulubione i wyszukiwanie | Wysoki | Katalog |
| 26 | Przygotowanie produkcyjne | Podstawowy | Prace równolegle z etapami 20–25 |
| 27 | Wdrożenie, szkolenie i utrzymanie | Podstawowy | Odbiory, treści i infrastruktura |
| 28 | PWA i rozszerzenia | Opcjonalny | Stabilna wersja produkcyjna |

### Etap 20 — interfejs PL/EN

- Lokalizowane menu, komunikaty, kontrolki odtwarzacza, wyszukiwarka i
  stany błędów; zapamiętanie języka interfejsu niezależnie od języka napisów.
- Oddzielne wersje językowe tytułów, opisów, biogramów i tekstów.
- Jawny fallback dla brakującego tłumaczenia, właściwe atrybuty lang/ARIA,
  metadane SEO i testy przełączania języka.
- Niezależne ścieżki napisów i czasy dla dostępnych języków.
  Kolejne języki poza PL/EN pozostają opcjonalne.

Odbiór: wszystkie uzgodnione widoki publiczne dostępne w PL/EN, brak
nieoznaczonych zastępczych tłumaczeń, zmiana języka nie resetuje nagrania
na jego stronie.

### Etap 21 — CMS i proces publikacji

- Logowanie, role administratora i redaktora; oddzielne autoryzowane API
  zapisu, zachowanie publicznego API do odczytu.
- Zarządzanie poetami, wykonawcami, utworami, biogramami, nagraniami,
  metadanymi, obrazami, kolekcjami i kategoriami edukacyjnymi.
- Import, walidacja, kadrowanie grafik, zastępowanie i wycofywanie plików;
  trwały magazyn poza bazą i kontenerami. Edycja nazw katalogowych bez
  niekontrolowanego przenoszenia plików.
- Edytor tekstów, tłumaczeń i segmentów czasowych (start/end), odsłuch,
  podgląd synchronizacji i wersjonowanie.
- Szkic, weryfikacja, publikacja, wycofanie, historia zmian i ochrona przed
  przypadkowym nadpisaniem.
- Rejestr źródeł, uprawnionych podmiotów, zakresu i okresu licencji;
  weryfikacja praw niezależna od statusu transkrypcji.

Odbiór: redaktor samodzielnie przygotowuje i aktualizuje kompletne nagranie,
przypisuje twórców i teksty, ustawia czasy oraz przekazuje materiał do
publikacji; nieuprawniony zapis i publiczny dostęp do szkiców są blokowane.

### Etap 22 — odtwarzacz i dostęp do szczegółów

- Uruchomienie dostępnego audio bez konieczności otwierania strony szczegółów.
- Kompaktowy odtwarzacz w dolnej części bieżącego widoku z tytułem,
  odtwórz/pauza i przejściem do szczegółów.
- Oddzielny widok nagrania z tekstem, wyborem PL/EN i dostępnym wideo.
- Uzgodnienie interakcji na urządzeniach dotykowych: ponowne wybranie
  utworu lub jawny przycisk szczegółów; brak zależności od najechania kursorem.
- Rozróżnienie samodzielnych, legalnie udostępnionych źródeł audio,
  plików wideo i osadzonych materiałów YouTube. Brak automatycznego
  wydzielania dźwięku z YouTube.

Odbiór: uruchomienie audio z listy, pauza i dostęp do szczegółów bez
niejednoznacznych gestów; brak udawania dostępności audio, gdy istnieje
wyłącznie źródło wideo. Szczegóły zachowują mechanizm napisów i wybór języka.

Ciągłość odtwarzania podczas zmiany podstron oraz równoczesna prezentacja
oryginału i tłumaczenia nie stanowią wymagań tego etapu.

### Etap 23 — kolekcje redakcyjne i nastroje

Kolekcje tematyczne umożliwiają odkrywanie poezji bez znajomości tytułu lub
autora. Przykładowe osie klasyfikacji: epoka, język, kraj, tematyka i emocje.

- Kolekcje epokowe i tematyczne, np. poezja polska XX wieku, poezja
  amerykańska, współczesna, romantyzm i odrodzenie.
- Odkrywanie poezji według emocji, np. zakochanie, samotność, tęsknota,
  strata bliskiej osoby, zachwyt nad światem i lęk przed przemijaniem.
- Model wiele-do-wielu: utwór może należeć do wielu kolekcji i kategorii.
  Metadane, kolejność i publikacja zarządzane w CMS, nie w kodzie frontendu.
- Prezentacja opublikowanych utworów i dostępnych nagrań w kolekcji.
  Klasyfikacja redakcyjna; bez wymogu AI, profilowania użytkownika lub
  automatycznego rozpoznawania emocji.

Odbiór: redaktor tworzy i modyfikuje kolekcję bez wdrożenia nowej wersji,
przypisuje utwory do wielu kategorii, a użytkownik przegląda wyłącznie
dostępne materiały. Puste kolekcje mają jawny stan lub nie są publikowane.
Warunkiem publikacji jest przygotowanie odpowiedniego katalogu przez redakcję.

### Etap 24 — rozbudowa edukacji

- Zachowanie obecnych poziomów edukacyjnych i kategorii Warte poznania.
- Podział treści na polecane wiersze, opracowania, biogramy i podcasty.
- Powiązanie materiałów z utworami, twórcami i poziomem edukacyjnym.
- Zarządzanie kategoriami i materiałami w CMS; źródła i rozróżnienie
  propozycji redakcyjnych od wymagań podstawy programowej.

Odbiór: zmiana kategorii, dodanie materiału i aktualizacja powiązań bez
zmian kodu; linki prowadzą do istniejących opublikowanych treści.

### Etap 25 — ulubione i wyszukiwanie

- Lokalny zapis ulubionych utworów i nagrań bez obowiązkowego konta.
- Weryfikacja limitów obecnego wyszukiwania przy większym katalogu;
  filtrowanie i paginacja po stronie API, jeśli wymaga tego skala.
- Uwzględnienie twórców, kolekcji, kategorii i wariantów językowych.

Odbiór: zapis pozostaje po odświeżeniu, wyniki nie ujawniają nieopublikowanych
treści, wyszukiwanie obsługuje uzgodniony rozmiar katalogu.

### Etap 26 — przygotowanie produkcyjne

- Testy integracyjne na PostgreSQL, testy frontendu i kluczowych ścieżek E2E,
  aktualizacje zależności, kontrola dostępu i walidacja uploadu.
- Audyt bezpieczeństwa i dostępności cyfrowej względem wymagań programu
  finansowania i uzgodnionego standardu WCAG AA.
- Wydajność katalogu i streamingu, dobór hostingu i magazynu plików,
  monitoring dostępności, błędów, pojemności i transferu.
- Automatyczne kopie bazy i mediów, retencja, próba odtworzenia,
  dokumentacja wdrożenia i procedura wycofania aktualizacji.

Odbiór: udokumentowane testy, raport z audytów i usunięcie uzgodnionych
niezgodności, próba odtworzenia danych oraz test obciążenia według
wcześniej przyjętych parametrów.

### Etap 27 — wdrożenie, szkolenie i utrzymanie

- Docelowe środowisko, domena, konfiguracja dostępu, migracja danych i
  odbiór na uzgodnionych urządzeniach.
- Instrukcje redakcyjne, techniczne i szkolenie z publikacji materiałów.
- Ustalenie zakresu obsługi incydentów, aktualizacji, kopii, monitoringu,
  czasu reakcji i przekazania systemu po zakończeniu współpracy.
- Plan kosztów infrastruktury i utrzymania w okresie trwałości projektu.

Odbiór: działająca platforma, udokumentowane procedury i samodzielna
publikacja próbnego materiału przez przeszkoloną redakcję.

### Etap 28 — PWA i rozszerzenia

Opcjonalnie: instalowalna PWA, dostęp offline do materiałów objętych
odpowiednią licencją, konta odbiorców i synchronizacja ulubionych,
kolejka odtwarzania, dodatkowe języki, analityka lub wspomaganie redakcji
narzędziami transkrypcji. Zakres do odrębnej analizy i wyceny.

## Harmonogram ramowy i rezultaty

Proponowana kolejność po zatwierdzeniu finansowania: analiza wymagań i
modelu treści; CMS i lokalizacja; odtwarzacz i kolekcje; edukacja i
wyszukiwanie; odbiory produkcyjne oraz szkolenie. Testy, dostępność i
bezpieczeństwo prowadzone równolegle. Terminy i budżet zależą od zakresu
zamówienia i przygotowania materiałów.

Rezultaty do uwzględnienia w dokumentacji finansowania:

| Rezultat | Sposób pomiaru |
| --- | --- |
| Platforma i CMS | Odbiór funkcjonalny oraz wdrożenie |
| Interfejs PL/EN | Dwie wersje językowe uzgodnionych widoków |
| Katalog i kolekcje | Liczba opublikowanych utworów, nagrań i kolekcji |
| Teksty i napisy | Liczba zweryfikowanych ścieżek oraz znaczników czasu |
| Materiały edukacyjne | Liczba materiałów i kategorii w CMS |
| Prawa do treści | Udokumentowana podstawa publikacji każdego materiału |
| Dostępność i bezpieczeństwo | Raporty testów i audytów |
| Trwałość | Procedury utrzymania, kopii i odtworzenia, plan finansowania |
| Szkolenie | Liczba przeszkolonych redaktorów i samodzielna publikacja |

Wartości docelowe zależne od produkcji treści, ruchu i czasu utrzymania
należy ustalić przed złożeniem wniosku. Nie stanowią obecnie zobowiązań.

## Podział prac i warunki realizacji

Zakres technologiczny: architektura, implementacja, integracje, testy,
infrastruktura, wdrożenie i utrzymanie. Zakres redakcyjno-artystyczny:
dobór i pozyskanie materiałów, produkcja nagrań, tłumaczenia, biogramy,
klasyfikacja, weryfikacja tekstów i czasów, prawa do publikacji, promocja
i organizacja finansowania.

Narzędzie synchronizacji nie zastępuje redakcyjnego odsłuchu i korekty
każdego nagrania. Publikacja materiału wymaga potwierdzenia uprawnień.
Warunki korzystania z kodu, odpowiedzialność, finansowanie oraz zakres
utrzymania wymagają odrębnych ustaleń przed realizacją prac produkcyjnych.
