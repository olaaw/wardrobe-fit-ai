---
name: wardrobeproject
description: >-
  Continue development of the wardrobe-fit-ai project from its current state
  and engineering roadmap, or start the app locally. Activate when the user
  invokes /wardrobeproject or asks to resume or run wardrobe-fit-ai.
---

# Wardrobe Fit AI — Produkt Fashion-Tech

- **Lokalizacja projektu:** `C:\Programowanie\Projekty\wardrobe-fit-ai`
- **Repozytorium GitHub:** `olaaw/wardrobe-fit-ai`
- **Uruchomienie aplikacji:** `mvn spring-boot:run` (UI: `http://localhost:8080`, Swagger UI: `http://localhost:8080/swagger-ui.html`)
- **Styl pracy:** Budujemy realny, przyciągający uwagę produkt fashion-tech (B2C + potencjał B2B) w Java 21 + Spring Boot + multimodalne AI + Chrome Extension, stawiając na efekt „wow”, minimalne tarcie i dystrybucję.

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
- [x] **Etap 5 — Efekt „Wow” (AI Vision + Landing Demo bez tarcia):** Dodać analizę zdjęć (metka / zrzut ekranu produktu) przez multimodalne AI oraz odświeżyć front pod produktowy landing page z natychmiastowym testem w 15 sekund.
- [ ] **Etap 6 — Publiczny produkt w chmurze (PostgreSQL + Deploy):** Przejście z lokalnego H2 na produkcyjny PostgreSQL, konfiguracja zmiennych środowiskowych i publiczne wdrożenie aplikacji.
- [ ] **Etap 7 — Viralowa wtyczka Chrome na prawdziwych sklepach:** Content script wykrywający produkt na stronach sklepów (np. Zalando, Zara, H&M, Vinted) i wstrzykujący przycisk „Sprawdź mój rozmiar” podpięty pod publiczne API.
- [ ] **Etap 8 — Data Flywheel i tryb B2B:** Dynamiczna kalibracja rozmiarówek marek na podstawie potwierdzonych zakupów/zwrotów oraz lekki widget JS dla sklepów e-commerce.

## Zasady zamykania etapu
1. Po każdej zmianie w kodzie Javy uruchom `mvn test` i upewnij się, że wszystkie testy przechodzą.
2. Przy zmianach w API lub `FitRecommendation` sprawdź spójność z `src/main/resources/static/index.html` i `chrome-extension/popup.js`.
3. Po zakończeniu etapu odhacz go na mapie w tym pliku i pomóż przygotować czysty commit na GitHuba.
