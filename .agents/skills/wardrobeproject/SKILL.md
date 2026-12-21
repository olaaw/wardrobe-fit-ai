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
  - [x] Globalne uczenie się przesunięć rozmiarówek (`BrandSizingRegistry` + `pwa/engine.js` + Supabase `brand_fit_signals` / `brand_calibration_summary`, opt-in zgoda w Ustawieniach, wygładzanie bayesowskie `prior = 6.0`, próg `>= 3` zgłoszeń, limit `±0.35`).
  - [x] Wykorzystanie długości z szafy (`GarmentLength`: `SHORT`/`REGULAR`/`LONG`) w `FitAdviceFormatter.buildLengthAdvice` (commit `5c93c85`).
  - [~] Lepsze rozróżnienie talia vs biodra/uda — zrobione: offset i notatki z różnicy talia–biodra z profilu; zostało: stan spodni (wysoki stan / biodrówki / gumka w pasie).
- [ ] **Etap 11 — Styl codzienny i Szafa Kapsułowa (Personal Stylist):**
  - Pytania w profilu/szafie o codzienny styl ubierania (np. casual, smart casual, elegancki, minimalizm) oraz „Co nowego chciałabyś/chciałbyś przymierzyć?” (odkrywcze propozycje fasonów poza dotychczasową strefą komfortu).
  - Rozbudowa `Moja szafa` o tryb **Szafa kapsułowa** — analiza brakujących elementów bazowych, gotowe zestawy z posiadanych ubrań ułatwiające codzienne wybory oraz podpowiedź, czego brakuje do spójnej kapsuły (z dobranym rozmiarem).

## Zasady zamykania etapu
1. Po każdej zmianie w kodzie Javy uruchom `mvn test`, a przy zmianach w `pwa/` uruchom `node --test tests/pwa-engine.test.mjs` (Node: `C:\Program Files\nodejs\node.exe` — nie ma go w `PATH` sesji; Maven: `C:\Programowanie\Apps\apache-maven-3.8.3\bin\mvn.cmd`) i podbij `CACHE_NAME` w `pwa/sw.js`. Do podglądu PWA lokalnie wystarczy `jwebserver` z JDK 21 (np. `-p 8791 -d <repo>`, adres `/pwa/`).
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
11. **Rozrzut rozmiarów w szafie liczony per strefa ciała (`hasHighWardrobeVariance`):** Nigdy nie porównuj surowych rozmiarów z całej szafy naraz. Rozrzut liczymy w strefie docelowej (`UPPER` / `LOWER`; dla `FULL_BODY` osobno sukienki, a przy `FITTED_PENCIL` cała szafa) i po normalizacji (`effectiveSizeRank − offset marki + offset kroju spodni`). Sylwetka Gruszka (góra `S`, dół `L`) czy `S` z H&M i `L` z Zary to spójne dane, a nie „niepewność” — mają dostać `BUY`, a nie wiecznie `TRY_TWO_SIZES`.
12. **Długość ≠ szerokość:** Feedback z `FitArea.LENGTH` („za krótkie / za długie”) nie przesuwa rozmiaru wszerz (`effectiveSizeRank` zwraca sam rozmiar) i nie trafia do `tightAreaHint`. Zamiast tego zasila `buildLengthAdvice` (razem z `GarmentLength` z szafy: przykrótkie → linia Tall, za długie → Petite / 7/8 / L30). Wymiary w cm z profilu wpływają na rozmiar tylko wąsko: różnica biodra − talia ≥ 28 cm dodaje `+0.15` przy sztywnych, dopasowanych dołach (bez dublowania offsetu Gruszka + ołówek) oraz szczerą notatkę o ryzyku.
13. **Jeden kontrakt dla dwóch silników (Java ↔ PWA):** Każdą zmianę logiki dopasowania wprowadzaj równolegle w `src/main/java/.../service` i `pwa/engine.js`, a nowy przypadek dopisuj do `tests/engine-parity-cases.json` — sprawdzają go jednocześnie `EngineParityContractTest` (`mvn test`) i `tests/pwa-engine.test.mjs` (`node --test`). Rozjazd wyników między silnikami traktujemy jak błąd.
14. **PWA na telefonie (zasady UX):** Intro drzwi szafy pokazujemy raz na sesję (`sessionStorage` `wardrobe_intro_opened_v1`) i pomijamy je przy reloadzie Service Workera oraz przy wejściu z udostępnienia. Manifest ma `share_target` (GET `title`/`text`/`url` → zakładka „Wklej opis”, potem czyszczenie query przez `history.replaceState`) i osobne ikony `any` oraz `maskable`. Na `<= 640px`: pola formularzy `font-size: 16px` (bez auto-zoomu na iOS), `env(safe-area-inset-*)`, zakładki trybów w siatce 2×2 / 3 kolumny, przycisk aparatu (`capture="environment"`) obok wyboru z galerii, a po wyniku automatyczne przewinięcie do karty werdyktu.
15. **Synchronizacja Supabase bez gubienia danych:** `pwa/cloud.js` przy konflikcie offline nie robi „ostatni zapis wygrywa”, tylko scala `wardrobe` i `history` po `id` (`mergeCloudStates`), z respektowaniem usunięć (`deletedWardrobeIds`, max 60) i unią `customBrands`. Nowe kolekcje w stanie aplikacji muszą mieć stabilne `id`, żeby merge działał.
