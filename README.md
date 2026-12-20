# Wardrobe Fit AI

A fashion-tech web application, Chrome/Edge extension, and embeddable e-commerce widget that predicts clothing sizes **without a tape measure** — using reference garments from your wardrobe, brand sizing calibration, fabric stretch, garment cut, AI Vision photo analysis, and honest fit verdicts (`BUY` / `TRY_TWO_SIZES` / `SKIP_HIGH_RISK`).

## Problem Statement
Online shoppers return a large share of clothing orders because:
- sizing varies drastically between brands (and even within a single brand depending on cut, silhouette, and fabric stretch),
- taking body measurements is inconvenient and error-prone,
- traditional size charts ignore how a specific garment actually fits in real life and rarely warn buyers about high-risk cuts.

## Key Features
1. **No-tape Wardrobe DNA & Profile:** Save 2–5 reference garments from your wardrobe (brand, category, size, silhouette, fabric type, length, and how they fit), plus optional height, body type, bra size, and gender mode. Sync across devices via a shareable visitor link.
2. **Multimodal AI + Deterministic Offline Fallback:**
   - **AI Vision (`/api/vision/analyze`):** Upload a clothing tag or product screenshot to extract brand, category, cut, silhouette, and fabric stretch automatically (protected by per-visitor rate limiting).
   - **Smart Description Parsing:** Paste raw Polish/English store descriptions; uses an OpenAI-compatible LLM when `OPENAI_API_KEY` is configured, with a deterministic rule-based parser offline.
3. **Honest Decision Verdicts & Margin of Error:** Outputs a primary size, optional borderline alternative size, confidence percentage (`HIGH` / `MEDIUM` / `LOW`), concrete risk notes, and a clear buyer-first verdict (`BUY`, `TRY_TWO_SIZES`, `SKIP_HIGH_RISK`).
4. **Side-by-Side Product Comparison (`/api/recommendations/compare`):** Compare two products directly to see which one carries lower return risk.
5. **Chrome / Edge Extension (Manifest V3):** Injects a floating Shadow DOM widget on store product pages (reading `application/ld+json` and page composition details) to check your size without leaving the store.
6. **Data Flywheel & B2B Mode:** Tracks real-world outcomes (`PASUJE` / `ZWROT`), exposes anonymized brand calibration insights (`/api/b2b/insights`), and provides a lightweight embeddable store script (`/widget.js`).

## Tech Stack
- **Backend:** Java 21 LTS, Spring Boot 3.4 (Web, Spring Data JPA, Jakarta Validation)
- **Database & Migrations:** PostgreSQL (production) + H2 file-based (local dev), Flyway migrations (`V1`–`V9`)
- **AI Integration:** `java.net.http.HttpClient` + Jackson — OpenAI-compatible Chat Completions & Vision API (works with OpenAI or Gemini OpenAI-compatible endpoints) + offline rule-based fallback
- **API Docs & Quality:** Springdoc OpenAPI / Swagger UI (`/swagger-ui.html`), JUnit 5, Spring MockMvc integration tests, GitHub Actions CI
- **Frontend & Distribution:**
  - Instant-launch **Mobile PWA** (`pwa/`: `index.html`, `styles.css`, `engine.js`, `cloud.js`, `ai.js`, `app.js`, `sw.js`, `manifest.webmanifest`, `icons/`) deployed to **GitHub Pages** (`https://olaaw.github.io/wardrobe-fit-ai/`) with **Supabase** (Auth + RLS + Realtime) and client-side Gemini Vision AI (zero server cold start!)
  - Spring Boot web UI (`src/main/resources/static/`), Chrome Extension (Manifest V3), and embeddable `widget.js`
- **Deployment:** GitHub Pages (`.github/workflows/deploy-pwa.yml`) for the instant PWA; Docker + Render (`Dockerfile`, `render.yaml`) for the Java backend API

## Instant Mobile PWA (GitHub Pages + Supabase)
The `pwa/` directory contains a zero-backend-latency Progressive Web App (modeled after an offline-first cache + Supabase Realtime architecture) that runs the complete sizing engine locally in the browser:
```powershell
python -m http.server 8095 --directory pwa
```
- **Offline-first cache:** `pwa/sw.js` (*stale-while-revalidate*) + instant `localStorage` boot.
- **Cloud sync:** Supabase Auth (e-mail + password) with `public.wardrobe_state` (RLS + Realtime).
- **AI Vision & Description Parsing:** Optional Gemini API key stored locally in browser settings (`wardrobe_gemini_key`, never synced or exported) with automatic multi-model retry/fallback.
- **Auto-deploy:** `.github/workflows/deploy-pwa.yml` publishes `pwa/` to GitHub Pages on push to `main`.

## Running Locally (Java Backend)
```bash
mvn spring-boot:run
```
Then open:
- App: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console (dev only): `http://localhost:8080/h2-console`

### Optional AI & Vision Mode (PowerShell)
```powershell
$env:OPENAI_API_KEY="your-api-key"
# Optional overrides (e.g. for Gemini OpenAI-compatible endpoint):
# $env:AI_BASE_URL="https://generativelanguage.googleapis.com/v1beta/openai"
# $env:AI_MODEL="gemini-2.5-flash-lite"
mvn spring-boot:run
```

### Optional Private Personal Mode
Set `APP_ACCESS_PIN` to lock all API & Swagger endpoints behind a PIN screen (`X-Wardrobe-Pin` header), and optionally `APP_OWNER_VISITOR_ID` so phone and desktop automatically share one unified wardrobe:
```powershell
$env:APP_ACCESS_PIN="1234"
$env:APP_OWNER_VISITOR_ID="ola"
mvn spring-boot:run
```

### Production / Docker
Build and run with PostgreSQL (`SPRING_PROFILES_ACTIVE=prod`):
```bash
docker build -t wardrobe-fit-ai .
docker run -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  -e SPRING_DATASOURCE_URL="jdbc:postgresql://host:5432/wardrobefit" \
  -e SPRING_DATASOURCE_USERNAME="wardrobefit" \
  -e SPRING_DATASOURCE_PASSWORD="secret" \
  -e OPENAI_API_KEY="your-api-key" \
  wardrobe-fit-ai
```
Cloud deployment configuration is provided in `render.yaml`.

## Running Tests
```bash
mvn test
node --test tests/pwa-engine.test.mjs
```

## Chrome / Edge Browser Extension (Manifest V3)
1. Open `chrome://extensions` (or `edge://extensions`) and enable **Developer mode**.
2. Click **Load unpacked** and select the `chrome-extension/` folder.
3. Open a store product page (e.g. Zara, Mohito, Reserved, H&M, Zalando) and use the floating **Wardrobe Fit AI** button or extension popup to get a size prediction directly on the page.

## Main API Endpoints
All user-scoped endpoints isolate data per visitor via the `X-Wardrobe-Visitor` header.

### Wardrobe & Profile
- `GET /api/wardrobe` — list saved reference garments
- `POST /api/wardrobe` — add a reference garment
- `POST /api/wardrobe/import` — bulk-import wardrobe items from pasted order history
- `PATCH /api/wardrobe/{id}` — update garment fit feedback
- `DELETE /api/wardrobe/{id}` — remove a reference garment
- `GET /api/profile` / `PUT /api/profile` — read or update user profile (height, body type, bra size, gender mode)
- `DELETE /api/session` — clear all visitor data

### Recommendations & AI Vision
- `POST /api/recommendations` — calculate size recommendation from raw description or structured fields
- `POST /api/recommendations/compare` — compare two target products side-by-side
- `GET /api/recommendations/history` — view recommendation history
- `PATCH /api/recommendations/{id}/outcome` — record real-world fit/return outcome
- `POST /api/vision/analyze` — analyze a garment tag or product screenshot (`multipart/form-data`)

### Brands & B2B
- `GET /api/brands` / `GET /api/brands/offsets` — list supported brands and sizing calibration offsets
- `GET /api/b2b/insights` — anonymized brand return & fit calibration insights

### Health & Private Access
- `GET /api/health` — lightweight healthcheck endpoint (public, used by Render & keep-alive)
- `GET /api/auth/status` / `POST /api/auth/verify` — check PIN mode status and verify access PIN
