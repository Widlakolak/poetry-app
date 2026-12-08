# Uwagi do MVP i dalszy rozwój

Aktualizacja: 08.12.2026.

## Etap 19.6

- [ ] Przenieść przewijany tekst wiersza nad kontrolki audio.
- [ ] Dopracować wygląd odtwarzacza na telefonie.
- [ ] Zachować wybór napisów PL/EN i możliwość ich wyłączenia.
- [ ] Sprawdzić pauzę, przewijanie, zmianę języka i widok bez tekstu.
- [ ] Sprawdzić odtwarzanie MP3, MP4 i YouTube.
- [ ] Wykonać build frontendu i sprawdzić widok po wdrożeniu.

Zakres: istniejący widok nagrania i CSS. Bez zmian bazy danych,
API i infrastruktury.

## Etap 19.7 - odebrany na QNAP

- [x] Portrety na ekranie głównym i profilach, właściwe proporcje i ikony zastępcze.
- [x] Responsywność, poziome przewijanie kafelków, dotychczasowe nagrania i napisy.
- [x] Import portretu Mirona Białoszewskiego. [Instrukcja portretów](CREATOR_PORTRAITS.md)

## Etap 19.8 - aktualizacja katalogu

- [x] Wdrożenie i odbiór na QNAP. Import przeszedł 12 z 12 testów, a archiwizacja 9 z 9.
- [x] Opublikowano sześć filmów i dziesięć portretów.
- [x] Wycofano interpretacje Piotra Natera i Niny Brown. Publicznie dostępna jest jedna wersja słuchowiska Broniewskiego.
- [x] Zachowano dotychczasowe nagrania, napisy i powiązania. [Procedura](CATALOG_IMPORT_19_8.md)

## Etap 19.8.1 - nawigacja i treści katalogowe

- [x] Bezpośrednie linki między poetami, wykonawcami, utworami i nagraniami.
- [x] Biografie i opisy z bazy wraz z komunikatami dla brakujących treści.
- [x] Trwałe slugi nagrań od V9 i przekierowania ze starych adresów UUID.
- [x] Wdrożenie i odbiór na QNAP, 20 z 20 testów pozytywnych. [Instrukcja i checklista](CATALOG_NAVIGATION_19_8_1.md)

## Etapy 19.9-19.11 - teksty, synchronizacja i końcowy odbiór

- [x] 19.9 i 19.9.1 - wdrożenie i odbiór na QNAP. Import w trybie zgodnego
      odczytu dodał 14 prywatnych ścieżek `DRAFT` dla 7 nagrań, 241 segmentów
      PL i 242 EN (483 łącznie). Każdy offset wynosi 0, segmenty są bez czasów.
      Ponowny import zwrócił 14 `UNCHANGED`, bez konfliktów i błędów.
      Snapshoty potwierdziły zachowanie wcześniejszych rekordów, a API pomijało
      nowe szkice. [Wyniki i instrukcja](TRANSCRIPT_IMPORT_19_9.md)
- [ ] 19.10 - Orientacyjna synchronizacja i publikacja napisów PL/EN.
      Wykonać odsłuch kontrolny i udostępnić zaakceptowane teksty i tłumaczenia.
      Sprawdzić oznaczenie synchronizacji orientacyjnej, podświetlanie
      i automatyczne przewijanie na komputerze i telefonie.
      [Procedura i checklista](TRANSCRIPT_IMPORT_19_9.md#checklista-odbioru-1910)
- [ ] 19.11 - przeprowadzić końcowy odbiór MVP na QNAP.

## Odtwarzacz - etap 20

Etap po MVP, do realizacji po uzyskaniu finansowania. Nie należy do zakresu
obecnego MVP.

- [ ] Pierwsze kliknięcie uruchamia audio bez zmiany podstrony.
- [ ] Globalny miniodtwarzacz na dole ekranu, z pauzą i wznowieniem.
- [ ] Nawigacja między podstronami nie zatrzymuje odtwarzania.
- [ ] Ponowne kliknięcie odtwarzanego utworu lub paska otwiera pełny widok
      nagrania z dostępnym wideo i napisami PL/EN.
- [ ] Zachować pozycję odtwarzania przy przejściu do pełnego widoku.
- [x] Przygotowano wersje audio sześciu filmów do wykorzystania w przyszłości.
- [ ] Dodać wersję audio nagrania Anthony’ego Hopkinsa, gdy będzie dostępna.

## Precyzyjna synchronizacja napisów PL/EN - etap 20.1

Etap po MVP, do realizacji po uzyskaniu finansowania.

- [ ] Dopasować teksty i tłumaczenia do faktycznej recytacji oraz wyznaczyć czasy segmentów.
- [ ] Zweryfikować czasy ręcznie i opublikować sprawdzone ścieżki.
- [ ] Zaplanować edycję znaczników czasu w panelu administratora. [Zakres etapu](../ROADMAP.md#etap-201---precyzyjna-synchronizacja-napisów-plen)

## Kolekcje - etap 21

- [ ] Poezja polska XX wieku.
- [ ] Poezja amerykańska.
- [ ] Poezja współczesna.
- [ ] Romantycy.
- [ ] Odrodzenie.
- [ ] Kolejne kolekcje w miarę rozbudowy katalogu.

## Nastroje - etap 21

- [ ] Zakochanie.
- [ ] Samotność.
- [ ] Tęsknota.
- [ ] Strata bliskiej osoby.
- [ ] Zachwyt nad światem.
- [ ] Lęk przed przemijaniem.

## Edukacja - etap 22

W ramach obecnych poziomów edukacyjnych dodać podział na:

- [ ] Polecane wiersze.
- [ ] Opracowania.
- [ ] Biogramy poetów.
- [ ] Podcasty.

## Pozostałe etapy

Ulubione (etap 23), pełny interfejs PL/EN (etap 24) i panel administracyjny (etap 25):
[ROADMAP.md](../ROADMAP.md).
