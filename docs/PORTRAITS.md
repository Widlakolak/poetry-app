# Portrety twórców

Portrety poetów i wykonawców znajdują się w katalogu `media/portraits`
na QNAP. Pliki WebP nie są częścią repozytorium ani obrazów Docker.

Migracja V7 dodaje opcjonalne pole `creator.portrait_key`. Wartość to
nazwa pliku, np. `miron-bialoszewski.webp`. Powiązanie wprowadzamy
po sprawdzeniu identyfikatora twórcy. Brak zdjęcia pozostawia dotychczasową
ikonę na kafelku. API zwraca `portraitUrl`, a zdjęcie jest dostępne przez
`GET /api/v1/creators/{id}/portrait`.

Po CI, scaleniu i publikacji obrazów:

1. Wykonać kopię bazy PostgreSQL przed migracją V7.
2. Przygotować katalog `media/portraits` w istniejącym katalogu Poetry App.
3. Umieścić w nim przygotowane pliki WebP i sprawdzić uprawnienia odczytu.
4. Wdrożyć backend i frontend; powiązać pliki z potwierdzonymi UUID twórców.
5. Sprawdzić kafelki, profile, brakujące zdjęcia oraz odtwarzanie na telefonie.

Nie potrzeba nowego kontenera, portu ani zmian Nginx.
