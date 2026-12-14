---
name: wardrobeproject
description: >-
  Continue development of the wardrobe-fit-ai project from its current state
  and engineering roadmap, or start the app locally. Activate when the user
  invokes /wardrobeproject or asks to resume or run wardrobe-fit-ai.
---

# Wardrobe Fit AI — Kontynuacja projektu

- **Lokalizacja projektu:** `C:\Programowanie\Projekty\wardrobe-fit-ai`
- **Repozytorium GitHub:** `olaaw/wardrobe-fit-ai`
- **Uruchomienie aplikacji:** `mvn spring-boot:run` (UI: `http://localhost:8080`, Swagger UI: `http://localhost:8080/swagger-ui.html`)
- **Styl pracy:** Bez wracania do podstaw Javy — rozwijamy realny produkt w Java 21 + Spring Boot, architekturę, testy, AI Engineering i standardy produkcyjne.

## Start sesji (wykonaj od razu)
1. Przeczytaj `AGENTS.md` (zasady i strukturę pakietów) oraz sprawdź `git status` i `git log -n 5 --oneline`.
2. Jeśli użytkowniczka prosi o uruchomienie aplikacji, odpal `mvn spring-boot:run` i wskaż `http://localhost:8080` oraz `http://localhost:8080/swagger-ui.html`.
3. W innym przypadku na podstawie poniższej mapy wskaż aktualny krok (pierwszy nieodhaczony `[ ]`) i zaproponuj konkretne działanie na tę sesję.

## Mapa rozwoju projektu
*(Po ukończeniu danego etapu zaktualizuj ten plik, zmieniając `[ ]` na `[x]`.)*

- [x] **Etap 1 — Odporność i testy AI:** Uodpornić `SmartProductDescriptionParser` (bezpieczne parsowanie enumów/JSON, wstrzykiwany `HttpClient`) i dopisać `SmartProductDescriptionParserTest`.
- [x] **Etap 2 — Walidacja i testy API profilu:** Dodać `@Valid` i ograniczenia w `UpdateProfileRequest` (`ProfileController`) oraz testy integracyjne `MockMvc`.
- [x] **Etap 3 — Refaktoryzacja silnika:** Wydzielić odpowiedzialności z `FitRecommendationEngine` (np. formatowanie porad / wnioskowanie sylwetki) oraz zweryfikować, czy `Main.java` jest jeszcze potrzebny.
- [x] **Etap 4 — Standardy produkcyjne:** Dodać GitHub Actions CI (`mvn test`), `Dockerfile`, migracje bazy (Flyway) oraz dokumentację OpenAPI/Swagger.

## Zasady zamykania etapu
1. Po każdej zmianie w kodzie Javy uruchom `mvn test` i upewnij się, że wszystkie testy przechodzą.
2. Przy zmianach w API lub `FitRecommendation` sprawdź spójność z `src/main/resources/static/index.html` i `chrome-extension/popup.js`.
3. Po zakończeniu etapu odhacz go na mapie w tym pliku i pomóż przygotować czysty commit na GitHuba.
