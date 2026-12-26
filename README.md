# ClaimEase — Backend API (Spring Boot 4.2.1 / Java 17)

**ClaimEase** is a production-hardened, 3-tier **AI-Assisted Vehicle Insurance Claims Management System** built for the Sri Lankan motor insurance industry. It manages the entire claim lifecycle — from roadside accident reporting and GPS-based Field Officer dispatch to PDPA-2022 compliant Before-vs-After AI visual damage inspection, competitive garage quotations, multi-tier manager approvals, final billing, and payment settlement.

- **Live Web Portal:** [https://claim.dsrzone.com](https://claim.dsrzone.com)
- **Live API Health:** [https://claimease-rg-ggb0c8fwapfhf3bs.centralindia-01.azurewebsites.net/actuator/health](https://claimease-rg-ggb0c8fwapfhf3bs.centralindia-01.azurewebsites.net/actuator/health)
- **Related Repositories:**
  - Web Portal: [`Claim-Ease-frontend`](https://github.com/damith-sandunika/Claim-Ease-frontend)
  - Mobile App (Expo): [`Claim-Ease-mobileApp`](https://github.com/damith-sandunika/Claim-Ease-mobileApp)

---

## System Architecture

```mermaid
flowchart TD
    Web["Web Portal (React 19 + Vite 8)\nAzure Static Web Apps"] -->|HTTPS REST + JWT| API["ClaimEase Backend\nSpring Boot 4.2.1 / Java 17\nAzure App Service"]
    Mob["Mobile App (Expo React Native)\nPolicyholder • Field Officer • Garage"] -->|HTTPS REST + JWT| API
    API --> DB[("Azure MySQL 8.4\n22 Entities • Composite Indexes\n@Version • sequence_counters")]
    API -->|"PDPA-2022 Zero-PII\n(PiiSanitizer)"| AI["OpenAI gpt-4o-mini / Gemini Vision"]
    API -->|AFTER_COMMIT Async| Ext["SMSGo Live SMS • Dynamic SMTP\nExpo Push API • Cloudinary"]
```

---

## How the System Works (6-Stage Claim Lifecycle)

1. **Policy Issuance & 4-Angle Vehicle Baseline:** Admin creates a policy linked to a Policyholder and uploads 4 original vehicle photos (`FRONT`, `REAR`, `LEFT`, `RIGHT`) plus profile avatars.
2. **Accident Reporting & GPS Auto-Dispatch:** Policyholder files a claim with GPS coordinates, photos, and incident notes. The backend validates policy coverage and auto-assigns the nearest available **Field Officer** (Haversine GPS distance with Sri Lankan district fallback).
3. **On-Site Field Inspection & AI Visual Marking:** Field Officer completes the 4-step inspection, uploads 4-angle damaged photos, and runs **Inspect with AI**. High-detail Vision compares **Before (Policy Original)** vs **After (Accident)** photos, marks exact damaged zones (`xPercent, yPercent, wPercent, hPercent`), grounds repair costs in the **Sri Lanka 2026 Repair Cost Benchmark** table + district multipliers, and auto-fills itemized parts.
4. **Competitive Garage Quotes & AI Quote Audit:** Claims Officer invites approved garages, compares itemized quotes side-by-side, and runs the **AI Garage Quote Fairness Auditor** to detect inflated line items and suggest net payout.
5. **Multi-Level Approval & AI Fraud Brief:** Claims are routed automatically by amount tier (`ApprovalRule`) to Claims Officer / Claims Manager / Admin. Managers receive an **AI Fraud Risk Score (0–100)** and formal English **Executive Brief** (translating Sinhala/Singlish descriptions).
6. **Final Bill, Settlement & Printable Documents:** Awarded garage submits the final invoice; staff records bank/cheque payment, generates official printable documents (Settlement Voucher, Payment Advice, Audit Dossier), and dispatches clean 3-line SMSGo SMS, SMTP Email, and Expo Push alerts.

---

## Key Engineering & Security Features

- **Sri Lanka PDPA (Act No. 9 of 2022) Zero-PII AI:** `PiiSanitizer` strips Name, NIC, Phone, Email, Address, Registration Plate, and GPS coordinates before any external OpenAI/Gemini call (verified with `PiiSanitizerTest`).
- **Strict State Machine:** `ClaimStateMachine` enforces legal status transitions (verified with `ClaimStateMachineTest`).
- **Concurrency & Scale (100+ claims/day × 365 days):**
  - Atomic `sequence_counters` table with `PESSIMISTIC_WRITE` locks for `POL-N`, `CLM-N`, `EMP-N`.
  - `@Version` optimistic locking on `Claim`, `GarageEstimate`, `ClaimApproval`.
  - Composite database indexes, SQL aggregate projections (`AVG`/`SUM`/`GROUP BY`), and `Pageable` server-side pagination.
  - `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` for reliable async SMS/Email/Push delivery.
- **Security Hardening:** Stateless JWT + Role-Based Access Control (6 roles), `AuthRateLimitFilter` (Login, Register, OTP Forgot Password with 5-attempt lockout, Google Sign-In, AI endpoints), `X-Trace-Id` MDC correlation logging, and `/actuator/health`.

---

## Tech Stack

- **Core:** Java 17, Spring Boot 4.2.1, Spring WebMVC, Spring Data JPA (Hibernate), Spring Security (JWT `jjwt`), Spring Mail, Spring Actuator
- **Database:** MySQL 8.4 (Azure Database for MySQL Flexible Server)
- **Integrations:** OpenAI (`gpt-4o-mini` Vision) / Google Gemini, SMSGo Sri Lanka HTTP API, Dynamic SMTP, Expo Push API, Cloudinary (with local disk fallback), Google OAuth2
- **CI/CD & Cloud:** GitHub Actions → Azure App Service (Linux)

---

## Local Setup & Environment Variables

```bash
# 1. Clone & enter repository
git clone https://github.com/damith-sandunika/Claim-Ease-backend.git
cd Claim-Ease-backend

# 2. Run unit tests
./mvnw test

# 3. Run locally (requires MySQL running on localhost:3306)
./mvnw spring-boot:run
```

### Key Production Environment Variables (Azure App Service)
| Variable | Purpose |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Azure MySQL 8.4 JDBC connection |
| `JWT_SECRET` | Strong 64+ char secret for JWT signing |
| `OPENAI_API_KEY` | OpenAI API key (`sk-...`) for Vision & JSON AI features |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Persistent cloud image storage |
| `APP_CORS_ALLOWED_ORIGINS` | Allowed frontend origins (`https://claim.dsrzone.com`) |

> SMSGo API key, SMTP credentials, AI provider/model, district cost multipliers, notification templates, and document layouts can all be configured dynamically at runtime via the Admin Portal (`/admin/settings/*`).
