# Rejestr wymagań i plan kolejnych prac

Aktualizacja: 01.12.2026.

Dokument uzupełnia [roadmapę](../ROADMAP.md) o wymagania zebrane po
demonstracji MVP, decyzje zakresowe, zależności i scenariusze odbioru.
Wszystkie pozycje poniżej pozostają planowane lub wymagają potwierdzenia.
Nie stanowią zgody na rozpoczęcie implementacji.

## Rejestr uwag do MVP

| ID | Wymaganie / propozycja | Decyzja | Etap |
| --- | --- | --- | --- |
| UX-01 | Tekst wiersza nad suwakiem odtwarzania audio | Dopracowanie istniejącego widoku | 19.6 |
| UX-02 | Uruchomienie nagrania audio bez otwierania szczegółów | Rozwój odtwarzacza | 22 |
| UX-03 | Kompaktowy odtwarzacz w dolnej części bieżącego ekranu | Rozwój odtwarzacza | 22 |
| UX-04 | Ponowne wybranie utworu otwiera tekst, tłumaczenie i dostępne wideo | Propozycja interakcji; porównać z jawnym przyciskiem szczegółów | 22 |
| UX-05 | Kolekcje prezentowane jako poziome kafle, na wzór aplikacji muzycznych | Własna stylistyka, dane z katalogu | 23 |
| CAT-01 | Kolekcje według epok, krajów i tematyki | Klasyfikacja redakcyjna | 23 |
| CAT-02 | Wybór poezji według aktualnego nastroju | Klasyfikacja redakcyjna | 23 |
| EDU-01 | Polecane wiersze, opracowania, biogramy i podcasty w Edukacji | Rozszerzenie modelu treści | 24 |
| CONTENT-01 | Uzupełnianie dostarczonych tekstów i tłumaczeń | Po sprawdzeniu źródła i praw | Prace redakcyjne |
| CONTENT-02 | Samodzielna wersja audio dla materiału dostępnego jako wideo | Wymagany legalnie dostarczony plik i uprawnienia | Prace redakcyjne / 22 |
| CONTENT-03 | Weryfikacja rzeczywistej treści nagrania i czasów wersów | Nie publikować niezweryfikowanej synchronizacji jako dokładnej | Prace redakcyjne / 21 |

Inspiracja aplikacjami muzycznymi dotyczy ergonomii odtwarzania, szybkiego
dostępu do szczegółów i prezentacji kolekcji. Nie zakłada kopiowania
identyfikacji wizualnej, kompletnego zakresu funkcji ani architektury
innego produktu.

### Granice zakresu

- Ciągłość odtwarzania przy przechodzeniu pomiędzy podstronami nie została
  ustalona jako wymaganie. Nie należy rozszerzać UX-02 ani UX-03 o tę funkcję.
- Równoczesne wyświetlanie oryginału i tłumaczenia nie zostało ustalone
  jako wymaganie. Pozostaje wybór pojedynczej dostępnej ścieżki PL/EN.
- Odtwarzanie audio i wideo to odrębne możliwości zależne od źródła.
  Integracja YouTube nie obejmuje pobierania lub wydzielania dźwięku.
- Nie tworzyć nieaktywnych kolekcji z fikcyjną zawartością ani pozorowanego
  mechanizmu rekomendacji. Nie zastępować działającego MVP atrapą.
- Nie wymaga się odtwarzania w tle systemu, ekranu blokady, playlist
  użytkownika ani personalizacji algorytmicznej. Ewentualny zakres
  tych funkcji wymaga osobnej decyzji.

## Etap 19.6 — plan implementacji

Status: przygotowany do odrębnej akceptacji. Prace nie zostały rozpoczęte.

### Przygotowanie

- [ ] Potwierdzić wersję kodu i obrazu wdrożonego na QNAP.
- [ ] Wykonać odbiór etapu 19.5 oraz bazowy test odtwarzania i napisów.
- [ ] Sprawdzić aktualną implementację `frontend/src/RecordingPage.tsx`,
      `frontend/src/TimedYouTubeEmbed.tsx` i `frontend/src/styles.css`.
- [ ] Zatwierdzić zakres UX-01 przed zmianą kodu.

### Zakres techniczny

- Zmienić układ widoku nagrania audio: nagłówek i metadane, wybór języka,
  przewijany tekst, istniejące kontrolki odtwarzania.
- Zachować synchronizację w oparciu o dotychczasowe `currentMs`,
  `durationMs`, `startMs/endMs` i oznaczenia jakości transkrypcji.
- Nie wymieniać natywnego odtwarzacza na własne kontrolki bez odrębnego
  wymagania. Wideo i YouTube pozostają widoczne.
- Zachować działanie przełącznika napisów, niedostępnych wersji językowych,
  komunikatów błędów i widoku bez transkrypcji.
- Sprawdzić wysokość przewijanego obszaru, długie wersy, kontrast,
  obsługę klawiaturą i ograniczenie animacji.
- Bez zmian w API, migracjach, routingu, Docker Compose, Nginx i Cloudflare.
  Bez nowych zależności, jeśli istniejące komponenty wystarczają.

### Odbiór

| ID | Scenariusz | Oczekiwany rezultat |
| --- | --- | --- |
| T01 | MP3 z tekstem | Tekst nad kontrolkami; odtwarzanie i przewijanie bez regresji |
| T02 | Zmiana PL/EN | Wybór dostępnej ścieżki bez resetowania pozycji |
| T03 | Wyłączenie napisów | Tekst znika, kontrolki pozostają dostępne |
| T04 | Brak tekstu lub języka | Czytelny komunikat, brak pozorowanych napisów |
| T05 | Pauza i zmiana pozycji | Podświetlenie odpowiada bieżącemu czasowi |
| T06 | Czasy orientacyjne | Oznaczenie przybliżenia pozostaje widoczne |
| T07 | MP4 i YouTube | Obraz i kontrolki dostępne, brak regresji napisów |
| T08 | Nieosiągalne źródło / błąd API | Obsłużony stan błędu bez blokowania nawigacji |
| T09 | Telefon 320–390 px, desktop i zoom 200% | Brak poziomego przewijania i niedostępnych kontrolek |
| T10 | Klawiatura i ograniczenie animacji | Zachowana dostępność istniejących interakcji |

Po implementacji: build frontendu, CI, review, publikacja obrazu i
kontrolowane wdrożenie. Status wdrożenia aktualizować dopiero po odbiorze
na rzeczywistym środowisku. Nie rozpoczynać etapu 20 automatycznie.

## Materiały i synchronizacja

Przed CMS stosowany jest dotychczasowy, kontrolowany proces importu.
Każdy materiał powinien zawierać co najmniej tytuł, autora, wykonawcę,
rodzaj źródła, język, informację o prawach i — jeżeli dostępny —
tekst odpowiadający faktycznej interpretacji.

- [ ] Pozyskać właściwy plik audio do wskazanego nagrania wideo, o ile
      uprawniony podmiot może go dostarczyć i zezwala na publikację.
- [ ] Zweryfikować teksty i tłumaczenia względem nagrań, z oznaczeniem
      autora, tłumacza, wydania i źródła.
- [ ] W przypadku nagrania T.S. Eliota (Prufrock) zweryfikować zgodność
      tekstu z interpretacją, w tym obecność lub brak motta w nagraniu.
      Nie traktować niesłyszanych fragmentów jako zsynchronizowanych.
- [ ] Uzupełnić rzeczywiste czasy segmentów, gdy dostępne; pozostawić
      status roboczy i brak publicznej widoczności niezatwierdzonych ścieżek.
- [ ] Sprawdzić powiązania materiałów PoetryStream z obecnym katalogiem,
      bez ponownego importowania duplikatów.

Nie umieszczać chronionych tekstów, plików multimedialnych, danych
kontaktowych ani prywatnych ustaleń w publicznym repozytorium.

## Kolekcje i emocje — założenia do etapu 23

Przykładowe kolekcje: poezja polska XX wieku, poezja amerykańska,
poezja współczesna, romantyzm, odrodzenie.

Przykładowe kategorie emocji: zakochanie, samotność, tęsknota, strata
bliskiej osoby, zachwyt nad światem, lęk przed przemijaniem.

Nazwy i przypisania wymagają zatwierdzenia redakcyjnego. Utwór może
należeć do kilku kategorii. Nie ma potrzeby gromadzenia historii nastroju
użytkownika. Dobór treści jest filtrowaniem katalogu, nie diagnozą
ani poradą psychologiczną.

Do ustalenia przed implementacją:

- [ ] Miejsce wejścia do kolekcji i nastrojów, bez naruszania ustalonej
      kolejności obecnych sekcji ekranu głównego.
- [ ] Model kolekcji (nazwa, opis, typ, grafika, kolejność i publikacja),
      klasyfikacja utworów oraz wersje językowe metadanych.
- [ ] Minimalna zawartość kolekcji przed jej publikacją.
- [ ] Powiązanie utworu z wieloma interpretacjami i wybór nagrania.
- [ ] Zachowanie dla utworu bez dostępnego audio albo wideo.
- [ ] Kryteria wyszukiwania oraz kolejność prezentacji wyników.

## Edukacja — założenia do etapu 24

Zachować istniejące poziomy: Najmłodsi, I–III, IV–VI, VII–VIII,
liceum/technikum oraz Warte poznania.

W obrębie poziomu przewidzieć polecane wiersze, opracowania, biogramy
i podcasty. Wymagane są źródła, powiązania z katalogiem oraz możliwość
edycji przez redakcję. Materiały informacyjne bez dostępnego nagrania
nie powinny mieć przycisku odtwarzania.

## Przygotowanie zakresu do finansowania

- [ ] Określić zakres obowiązkowy i opcjonalny na podstawie roadmapy.
- [ ] Potwierdzić liczbę nagrań, tłumaczeń, ścieżek napisów i materiałów
      edukacyjnych oraz odpowiedzialność za ich przygotowanie.
- [ ] Oszacować nakład technologiczny według etapów oraz osobno koszty
      infrastruktury, audytów i późniejszego utrzymania.
- [ ] Ustalić mierzalne rezultaty, kryteria odbioru i wymagania dostępności.
- [ ] Potwierdzić warunki programu dotyczące praw do kodu i materiałów,
      kwalifikowalności kosztów, wyboru wykonawców i trwałości.
- [ ] Uzgodnić zakres odpowiedzialności, licencjonowania, utrzymania
      oraz przekazania infrastruktury przed rozpoczęciem prac produkcyjnych.

Nie przyjmować niepotwierdzonych kwot, harmonogramów ani zobowiązań
jako zatwierdzonego budżetu projektu.

## Aktualizacja rejestru

Nowe wymaganie otrzymuje identyfikator, opis, decyzję zakresową i przypisanie
do etapu. Przed rozpoczęciem implementacji należy potwierdzić zależności,
kryteria odbioru i zakres zmian. Po wykonaniu odnotować status kodu, CI,
publikacji i odbioru wdrożenia oddzielnie. Pomysły niewłączone do aktualnego
etapu pozostają w rejestrze, bez automatycznego rozszerzania zakresu.
