# Wardrobe Fit AI

A smart clothing size and fit recommendation web application that predicts the right size **without measuring yourself with a tape measure** — using reference garments already in your wardrobe, fabric composition, garment cut, and an explicit **confidence / margin-of-error** score.

## Problem Statement
Online shoppers frequently return clothes because:
- sizing varies drastically between brands (and even within a single brand depending on cut and fabric stretch),
- taking body measurements is inconvenient and error-prone,
- traditional size tables ignore how a specific garment actually fits.

## Key Features
1. **No-tape wardrobe profile:** Save 2–5 reference garments from your wardrobe (brand, category, size, and how it fits).
2. **Automatic product description parsing (AI + offline fallback):** Paste a raw store product description (e.g. *"Mohito sukienka ołówkowa dopasowana, 98% bawełna, 2% elastan"*). Uses an OpenAI-compatible LLM when `OPENAI_API_KEY` is set, with a deterministic Polish/English rule-based fallback offline.
3. **Transparent margin of error:** Outputs a primary recommended size, an optional borderline alternative size, a confidence percentage (`HIGH` / `MEDIUM` / `LOW`), and concrete risk notes.
4. **Fit & return tracking:** Persists wardrobe items and recommendation history in an H2 database, allowing users to mark real-world fit outcomes (`PASUJE` / `ZWROT`).

## Tech Stack
- **Language:** Java 21 LTS
- **Framework:** Spring Boot 3.4 (Web, Data JPA, Validation)
- **Database:** H2 (file-based persistence in `./data/` + H2 Console)
- **AI Integration:** `java.net.http.HttpClient` + Jackson (OpenAI Chat Completions JSON mode with offline fallback)
- **Testing:** JUnit 5, Spring MockMvc integration tests
- **Frontend:** Vanilla HTML/CSS/JS served from Spring Boot static resources

## Running Locally
```bash
mvn spring-boot:run
```
Then open: `http://localhost:8080`

Optional AI mode (PowerShell):
```powershell
$env:OPENAI_API_KEY="your-api-key"
mvn spring-boot:run
```

## Running Tests
```bash
mvn test
```

## Chrome / Edge Browser Extension (Manifest V3)
1. Start the backend server (`mvn spring-boot:run`).
2. Open `chrome://extensions` (or `edge://extensions`) and enable **Developer mode**.
3. Click **Load unpacked** and select the `chrome-extension/` folder.
4. Open any store product page (e.g. Mohito, Zara, Reserved) and click the **Wardrobe Fit AI** extension icon to get a size prediction directly on the page.

## Main API Endpoints
- `GET /api/wardrobe` — list saved reference garments
- `POST /api/wardrobe` — add a reference garment
- `DELETE /api/wardrobe/{id}` — remove a reference garment
- `POST /api/recommendations` — calculate size recommendation from raw description or structured fields
- `GET /api/recommendations/history` — view recommendation history
- `PATCH /api/recommendations/{id}/outcome` — record real-world fit/return outcome
