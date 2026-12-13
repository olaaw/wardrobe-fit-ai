# Wardrobe Fit AI

A smart clothing size and fit recommendation engine that predicts the right size **without measuring yourself with a tape measure** — using reference garments already in your wardrobe, fabric composition, garment cut, and an explicit **confidence / margin-of-error** score.

## Problem Statement
Online shoppers frequently return clothes because:
- sizing varies drastically between brands (and even within a single brand depending on cut and fabric stretch),
- taking body measurements is inconvenient and error-prone,
- traditional size tables ignore how a specific garment actually fits in problem areas (bust, waist, hips, length).

## Core Idea
1. **No-tape user profile:** Users provide 3–5 reference garments from their wardrobe (brand, category, size, and how it fits — e.g. *fits well*, *tight in hips*, *loose in waist*).
2. **Product & fabric context:** Recommendations account for garment cut (`SLIM`, `REGULAR`, `OVERSIZE`) and stretch (`NONE`, `LOW`, `HIGH`).
3. **Transparent margin of error:** Instead of a blind *"Buy M"*, the engine outputs a recommended size, a confidence percentage, and concrete risk notes (e.g. *"85% confidence — no elastane, may feel snug in the hips"*).

## Roadmap
- [x] **Stage 0:** Project setup (Java 21, Maven, JUnit 5, GitHub)
- [ ] **Stage 1:** Core sizing & fit recommendation engine (Java Core + JUnit 5 unit tests)
- [ ] **Stage 2:** REST API & persistence (Spring Boot, validation, SQL / JPA)
- [ ] **Stage 3:** AI layer (extracting cut/fabric/model metadata from store product descriptions)
- [ ] **Stage 4:** Simple web UI / browser extension for real-user testing

## Tech Stack (Planned)
- **Language:** Java 21 LTS
- **Build & Test:** Maven, JUnit 5
- **Backend (Stage 2+):** Spring Boot, Spring Data JPA
- **AI Integration (Stage 3+):** LLM API integration

## Running Locally
```bash
mvn test
```
