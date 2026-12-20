---
name: wardrobeproject
description: >-
  Continue development of the wardrobe-fit-ai project from its current state
  and engineering roadmap. Activate when the user invokes /wardrobeproject or
  asks to resume work on wardrobe-fit-ai.
---

# Wardrobe Fit AI — Produkt Fashion-Tech

- **Lokalizacja projektu:** `C:\Programowanie\Projekty\wardrobe-fit-ai`
- **Repozytorium GitHub:** `olaaw/wardrobe-fit-ai`
- **Szybka wersja mobilna PWA (GitHub Pages + Supabase):** folder `pwa/` wdrażany przez `.github/workflows/deploy-pwa.yml` pod `https://olaaw.github.io/wardrobe-fit-ai/` · projekt Supabase `wardrobe-fit` (`hrnegzivbzauotbgvxaj`, region `eu-central-1`, tabela `public.wardrobe_state` z RLS + Realtime) · klucz Gemini API zapisywany lokalnie w Ustawieniach (`wardrobe_gemini_key`).
- **Styl pracy:** Budujemy realny, przyciągający uwagę produkt fashion-tech (B2C + potencjał B2B) w Java 21 + Spring Boot + multimodalne AI + Chrome Extension oraz lekką, natychmiastową wersję PWA w `pwa/`, stawiając na efekt „wow”, minimalne tarcie i dystrybucję.

## Start sesji (wykonaj od razu)
1. Jeśli projekt nie jest otwarty jako workspace, odwołuj się bezpośrednio do ścieżki `C:\Programowanie\Projekty\wardrobe-fit-ai`.
2. Przeczytaj `AGENTS.md` (zasady i strukturę pakietów) oraz sprawdź `git status` i `git log -n 5 --oneline`.
3. Na podstawie poniższej mapy wskaż aktualny krok (pierwszy nieodhaczony `[ ]`) i zaproponuj konkretne działanie na tę sesję.

## Mapa rozwoju projektu
*(Po ukończeniu danego etapu zaktualizuj ten plik, zmieniając `[ ]` na `[x]`.)*

- [x] **Etap 1 — Odporność i testy AI:** Uodpornić `SmartProductDescriptionParser` (bezpieczne parsowanie enumów/JSON, wstrzykiwany `HttpClient`) i dopisać `SmartProductDescriptionParserTest`.
- [x] **Etap 2 — Walidacja i testy API profilu:** Dodać `@Valid` i ograniczenia w `UpdateProfileRequest` (`ProfileController`) oraz testy integracyjne `MockMvc`.
- [x] **Etap 3 — Refaktoryzacja silnika:** Wydzielić odpowiedzialności z `FitRecommendationEngine` (np. formatowanie porad / wnioskowanie sylwetki) oraz zweryfikować, czy `Main.java` jest jeszcze potrzebny.
- [x] **Etap 4 — Standardy produkcyjne:** Dodać GitHub Actions CI (`mvn test`), `Dockerfile`, migracje bazy (Flyway) oraz dokumentację OpenAPI/Swagger.
- [x] **Etap 5 — Efekt „Wow” (AI Vision + Landing Demo bez tarcia):** Dodać analizę zdjęć (metka / zrzut ekranu produktu) przez multimodalne AI oraz odświeżyć front pod produktowy landing page z natychmiastowym testem w 15 sekund.
- [x] **Etap 6 — Publiczny produkt w chmurze (PostgreSQL + Deploy):** Przejście z lokalnego H2 na produkcyjny PostgreSQL, konfiguracja zmiennych środowiskowych i publiczne wdrożenie aplikacji.
- [x] **Etap 7 — Viralowa wtyczka Chrome na prawdziwych sklepach:** Content script wykrywający produkt na stronach sklepów (np. Zalando, Zara, H&M, Vinted) i wstrzykujący przycisk „Sprawdź mój rozmiar” podpięty pod publiczne API.
- [x] **Etap 8 — Data Flywheel i tryb B2B:** Dynamiczna kalibracja rozmiarówek marek na podstawie potwierdzonych zakupów/zwrotów oraz lekki widget JS dla sklepów e-commerce.
- [ ] **Etap 9 — Przymierzalnia Live (AI Vision w sklepie stacjonarnym):** Analiza zdjęcia z przymierzalni (wybór sklepu lub wykrycie z lokalizacji GPS / zdjęcia metki) zwracająca werdykt (`PASUJE` / `NA GRANICY` / `ZMIEŃ`), konkretny docelowy rozmiar (`L` zamiast `M`), rekomendację koloru oraz alternatywnego fasonu/modelu (z opcjonalnym kontekstem miasta/województwa).
- [ ] **Etap 10 — Ulepszenia silnika dopasowania (Data Flywheel & precyzja):**
  - Globalne uczenie się przesunięć rozmiarówek (`BrandSizingRegistry`) na podstawie zbiorczych, anonimowych zwrotów wszystkich użytkowników.
  - Wykorzystanie długości z szafy (`GarmentLength`: `SHORT`/`REGULAR`/`LONG`) w `FitAdviceFormatter.buildLengthAdvice`.
  - Lepsze rozróżnienie talia vs biodra/uda i stanu spodni (wysoki stan / biodrówki / gumka w pasie).
- [ ] **Etap 11 — Styl codzienny i Szafa Kapsułowa (Personal Stylist):**
  - Pytania w profilu/szafie o codzienny styl ubierania (np. casual, smart casual, elegancki, minimalizm) oraz „Co nowego chciałabyś/chciałbyś przymierzyć?” (odkrywcze propozycje fasonów poza dotychczasową strefą komfortu).
  - Rozbudowa `Moja szafa` o tryb **Szafa kapsułowa** — analiza brakujących elementów bazowych, gotowe zestawy z posiadanych ubrań ułatwiające codzienne wybory oraz podpowiedź, czego brakuje do spójnej kapsuły (z dobranym rozmiarem).

## Zasady zamykania etapu
1. Po każdej zmianie w kodzie Javy uruchom `mvn test`, a przy zmianach w `pwa/` uruchom `node --test tests/pwa-engine.test.mjs` i podbij `CACHE_NAME` w `pwa/sw.js`.
2. Przy zmianach w API lub `FitRecommendation` sprawdź spójność z `src/main/resources/static/index.html`, `src/main/resources/static/app.js`, `pwa/engine.js` i `chrome-extension/popup.js` / `content.js`.
3. Po zakończeniu etapu odhacz go na mapie w tym pliku i pomóż przygotować czysty commit na GitHuba.
4. Gdy w trakcie sesji ustalimy ważne zasady UX/produktowe lub wyłapiemy błąd, przypomnij użytkowniczce o użyciu komendy `/learn`, aby utrwalić tę wiedzę na przyszłość.

## Utrwalone zasady (/learn)
1. **Weryfikacja E2E w przeglądarce:** Po każdej zmianie w `index.html` zawsze weryfikuj formularze end-to-end w przeglądarce (nie tylko `mvn test`), sprawdzając rzeczywiste żądania HTTP (`200`/`201`), trwałość po przeładowaniu i brak błędów w konsoli JS.
2. **Prosty, płaski interfejs bez duplikatów:** Utrzymuj czytelny, płaski UI bez zbędnych cieni i duplikowania formularzy w różnych zakładkach (jedno źródło edycji + podsumowanie gdzie indziej).
3. **Szczerość produktu wobec użytkownika:** Aplikacja stoi po stronie kupującego — zamiast sztucznie zachęcać do zakupu, ma szczerze ostrzegać przed ryzykiem zwrotu (`SKIP_HIGH_RISK` / `TRY_TWO_SIZES`).
4. **Styl wizualny — Editorial Espresso Atelier + Osobista Asystentka (zero fioletowego „AI SaaS”):** Domyślny motyw to ciepły ciemny **Warm Espresso + Złoty Piasek** (`#1A1715` / `#24201C` / `#D6B588`, akcent terakoty `#D4896A`), a opcjonalny tryb jasny to przytulny, głęboki **latte / taupe** (`#D8CDBC` / `#E4DBC9`, bez rażącej bieli). Typografia: szeryfowe nagłówki i rozmiar (*Cormorant Garamond*) + *DM Sans*. Aplikacja ma wyglądać i mówić jak **osobista doradczyni / stylistka**, a nie techniczny dashboard AI.
5. **Rozdzielony frontend i spokojny nagłówek:** Utrzymuj podział na `index.html`, `styles.css` i `app.js` (nie wracaj do jednego monolitycznego pliku). Techniczne akcje (`Wyczyść zapisane dane`, `Tryb dla sklepów B2B`) trzymaj dyskretnie w stopce, a nie na górnym pasku.
6. **Weryfikacja widoku mobilnego (`390×844`):** Po większych zmianach w UI sprawdzaj również układ na ekranie telefonu — nagłówek ma być nieprzyklejony (`position: static` dla `<= 640px`), zakładki w jednej linii, a całość bez poziomego przewijania.
7. **Szybka aplikacja osobista PWA (GitHub Pages + Supabase):** Codzienna wersja mobilna żyje w `pwa/` (adres `https://olaaw.github.io/wardrobe-fit-ai/`, deploy przez `.github/workflows/deploy-pwa.yml`), korzysta z lokalnego silnika dopasowania (`pwa/engine.js`), cache'u `pwa/sw.js` (*stale-while-revalidate*), chmury **Supabase** (`hrnegzivbzauotbgvxaj`, `public.wardrobe_state` z RLS + Realtime, logowanie e-mail + hasło) oraz bezpośredniego Gemini API (`pwa/ai.js`, klucz tylko w `localStorage`, nigdy w repo ani eksporcie JSON). Przy zmianach w `pwa/` podbijaj wersję `CACHE_NAME` w `pwa/sw.js`. Backend Java/Spring Boot w `src/` zostaje w repo jako projekt portfolio (`mvn test` zawsze na zielono).
8. **Profil jako jedyne źródło edycji sylwetki, wymiarów i kolorystyki (bez wagi):** Pełna edycja danych użytkownika (wzrost, sylwetka, biustonosz, opcjonalne wymiary w cm: biust/klatka, talia, biodra oraz prosta kolorystyka: tonacja + opcjonalny typ urody) żyje wyłącznie w zakładce **Profil i historia**, a w **Mojej szafie** pokazujemy tylko zwięzłe podsumowanie z linkiem do edycji. Nie dodajemy wagi (kg) — zamiast niej wspieramy opcjonalne wymiary w cm.
9. **Szybkość i UX analizy zdjęć (AI Vision + A vs B):** Zdjęcia przed wysyłką do `/api/vision/analyze` kompresujemy w przeglądarce (max ~1024 px, JPEG), dane startowe ładujemy równolegle (`Promise.all`), a w **Porównaj A vs B** oraz pojedynczym trybie zdjęcia AI samo rozpoznaje kategorię, fason, materiał i kolor — użytkownik opcjonalnie dopisuje tylko sklep/kolor i może rozwinąć korektę szczegółów.
10. **Aktualizacje Service Workera PWA i weryfikacja bez starego cache'u:** W `pwa/app.js` rejestruj Service Workera z `{ updateViaCache: 'none' }` i nasłuchuj `controllerchange` (z jednorazowym `window.location.reload()` tylko przy wymianie istniejącego kontrolera), a przy zmianach w `pwa/` zawsze podbijaj `CACHE_NAME` w `pwa/sw.js` i weryfikuj UI w przeglądarce na świeżym porcie/originie (lub po wyczyszczeniu SW), aby uniknąć fałszywych wyników ze starego cache'u *stale-while-revalidate*.
