# AGENTS.md — Wardrobe Fit AI

## Project Overview
**Wardrobe Fit AI** is a Java 21 + Spring Boot 3.4 web application and Chrome/Edge (Manifest V3) extension that predicts clothing sizes **without body measurements**, using reference garments from the user's wardrobe, brand calibration offsets, fabric stretch, garment cut, and confirmed fit history.

## Tech Stack & Environment
- **Language:** Java 21 LTS
- **Build & Test:** Apache Maven 3.8.3 (`mvn test`, `mvn spring-boot:run`)
- **Framework:** Spring Boot 3.4.3 (Web, Spring Data JPA, Jakarta Validation)
- **Database:** H2 file-based (`./data/wardrobefit`, gitignored) in runtime; in-memory H2 in integration tests
- **Frontend:** Vanilla HTML/CSS/JS in `src/main/resources/static/index.html`
- **Browser Extension:** Manifest V3 in `chrome-extension/`

## Package Structure
- `com.olaaw.wardrobefit.model` — Pure Java domain enums & records (`StandardSize` with EU `34..42` mapping, `GarmentCategory`, `FitFeedback`, `FitArea`, `GarmentCut`, `FabricStretch`, `FitPreference`, `ReferenceGarment`, `TargetProduct`, `FitRecommendation`, `ConfidenceLevel`). Keep free of Spring/JPA annotations.
- `com.olaaw.wardrobefit.service` — Pure Java sizing logic (`BrandSizingRegistry`, `FitRecommendationEngine`). Wired as Spring beans in `WardrobeFitApplication`.
- `com.olaaw.wardrobefit.ai` — Product description parsing (`ProductDescriptionParser`, `RuleBasedProductDescriptionParser` offline fallback, `SmartProductDescriptionParser` OpenAI-compatible client via `java.net.http.HttpClient`).
- `com.olaaw.wardrobefit.persistence` — JPA entities and Spring Data repositories (`WardrobeItemEntity`, `RecommendationHistoryEntity`).
- `com.olaaw.wardrobefit.api` — REST controllers (`WardrobeController`, `RecommendationController`), validated request/response DTOs, `GlobalExceptionHandler`, `CorsConfig`.

## Development Rules
1. Always run `mvn test` after making Java changes and verify all tests pass before committing.
2. Keep `model` and `service` packages decoupled from Spring/JPA dependencies.
3. Never commit `./data/` (local H2 DB files) or API keys (`OPENAI_API_KEY`).
4. When changing API payloads or `FitRecommendation` fields, update both `src/main/resources/static/index.html` and `chrome-extension/popup.js`.
5. Keep `README.md` up to date when adding endpoints, features, or configuration properties.
