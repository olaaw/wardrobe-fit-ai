# AGENTS.md — Wardrobe Fit AI

## Project Overview
**Wardrobe Fit AI** is a Java 21 + Spring Boot 3.4 web application, Chrome/Edge (Manifest V3) extension, and embeddable B2B widget that predicts clothing sizes **without body measurements**, using reference garments from the user's wardrobe, brand calibration offsets, fabric stretch, garment cut, AI Vision photo analysis, and confirmed fit history.

## Tech Stack & Environment
- **Language:** Java 21 LTS
- **Build & Test:** Apache Maven (`mvn test`, `mvn spring-boot:run`)
- **Framework:** Spring Boot 3.4.3 (Web, Spring Data JPA, Jakarta Validation, Springdoc OpenAPI)
- **Database:** H2 file-based (`./data/wardrobefit`, gitignored) locally; PostgreSQL in `prod` profile (`application-prod.properties`, `render.yaml`); Flyway migrations (`src/main/resources/db/migration/V1__*.sql`..`V9__*.sql`); in-memory H2 in tests
- **Frontend:** Instant-launch mobile PWA in `pwa/` (GitHub Pages + Supabase + Gemini AI, tested with `node --test tests/pwa-engine.test.mjs`) and Spring Boot static UI in `src/main/resources/static/` (`index.html`, `styles.css`, `app.js`, `manifest.webmanifest`, `widget.js`)
- **Browser Extension:** Manifest V3 in `chrome-extension/` (`manifest.json`, `background.js`, `content.js`, `popup.html`, `popup.css`, `popup.js`)

## Package Structure
- `com.olaaw.wardrobefit.model` — Pure Java domain enums & records (`StandardSize`, `GarmentCategory`, `FitFeedback`, `FitArea`, `GarmentCut`, `GarmentSilhouette`, `GarmentLength`, `FabricStretch`, `FabricType`, `TrouserFit`, `FitPreference`, `BodyType`, `BraSize`, `BraCup`, `GenderMode`, `UserProfile`, `ReferenceGarment`, `TargetProduct`, `FitRecommendation`, `FitDecisionVerdict`, `ConfidenceLevel`). Keep free of Spring/JPA annotations.
- `com.olaaw.wardrobefit.service` — Pure Java sizing & advice logic (`BrandSizingRegistry`, `FitRecommendationEngine`, `FitAdviceFormatter`). Wired as Spring beans in `WardrobeFitApplication`.
- `com.olaaw.wardrobefit.ai` — Product description parsing (`ProductDescriptionParser`, `RuleBasedProductDescriptionParser` offline fallback, `SmartProductDescriptionParser`) and multimodal image analysis (`GarmentVisionAnalyzer`, `OpenAiGarmentVisionAnalyzer`, `GarmentVisionResult`).
- `com.olaaw.wardrobefit.persistence` — JPA entities and Spring Data repositories (`WardrobeItemEntity`, `RecommendationHistoryEntity`, `UserProfileEntity`).
- `com.olaaw.wardrobefit.api` — REST controllers (`WardrobeController`, `RecommendationController`, `ProfileController`, `VisionController`, `BrandController`, `B2bController`, `SessionController`, `HealthController`, `AuthController`), validated DTOs, `PrivateAccessFilter`, `VisitorContext`, `VisionRateLimiter`, `GlobalExceptionHandler`, `CorsConfig`.

## Development Rules
1. Always run `mvn test` and `node --test tests/pwa-engine.test.mjs` after making engine/API changes and verify all tests pass before committing.
2. Keep `model` and `service` packages decoupled from Spring/JPA dependencies.
3. Never commit `./data/` (local H2 DB files) or API keys (`OPENAI_API_KEY`).
4. When changing API payloads or `FitRecommendation` fields, update `src/main/resources/static/app.js`, `src/main/resources/static/index.html`, and `chrome-extension/popup.js` / `content.js`.
5. Keep `README.md` up to date when adding endpoints, features, or configuration properties.
