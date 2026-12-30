# Architectural Decisions & Trade-Offs

## 1. Rule-Based Engine vs. Machine Learning
- **Decision:** Deterministic, config-driven rule engine (`PricingEngine`).
- **Why:** For an assignment without a large verified dataset of completed used-bike transactions, an ML model would either overfit synthetic numbers or act as an unexplainable black box. Rules give immediate auditability, predictable boundary behavior, and a rupee-by-rupee explanation buyers and sellers can trust.
- **Future path:** Once real sale outcomes are collected, rules can serve as a baseline/prior while a model tunes category-specific depreciation curves or regional multipliers.

## 2. Additive Adjustments vs. Compounded Adjustments
- **Decision:** Depreciation (`R`) is compounded annually; all 17 condition/legal/demand factors are **additive percentages of the depreciated base `A`**, summed and clamped to `[-40%, +12%]`.
- **Why:** Additive percentages make each line item easy to read and sum mentally (`ex-showroom - depreciation + line items = market price`). Compounding 17 small percentages hides the marginal effect of each factor and creates order-dependent rounding artifacts.
- **Trade-off:** Additive stacking can push extreme bikes strongly negative (e.g., Golden Test 2 hits `-90%`). The `[-40%, +12%]` cap and `10%` ex-showroom floor prevent unrealistic near-zero or negative valuations.

## 3. Illustrative Catalog Prices & Unverified Weights
- **Decision:** Seed ~22 popular Indian petrol motorcycle variants in Flyway (`V2__seed_catalog_and_cities.sql`) explicitly tagged `price_label = 'illustrative'`, and keep all weights externalized in config.
- **Why:** No live OEM pricing feed or transaction dataset is wired up. Labelling prices `illustrative` in the DB, API, UI, and docs prevents misleading users while keeping the end-to-end flow testable.

## 4. Exact Reconciliation Invariant
- **Decision:** Add an explicit `Rounding` line computed as `M - runningTotal` so that `exShowroomPrice + sum(breakdown.rupeeImpact) == marketPrice` holds to the exact rupee.
- **Why:** Individual adjustment lines are rounded to 2 decimal places (`HALF_UP`), which can otherwise drift by a few paise from `V` before the ₹500 rounding step. Reconciling inside the `Rounding` line guarantees users never see a table whose column doesn't sum to the headline number.

## 5. Pure Java Engine + Injected `Clock`
- **Decision:** Keep `com.bikevalue.pricing` completely free of Spring and JPA annotations, and inject `java.time.Clock`.
- **Why:** Makes golden tests and boundary tests fast (`~0.1s`), deterministic across dates, and decoupled from framework upgrades.

## 6. Storing Snapshots as `TEXT` Instead of `JSONB`
- **Decision:** Persist `inputs_json`, `breakdown_json`, and `confidence_reasons_json` as `TEXT` columns alongside indexed scalar summary columns (`user_id`, `market_price`, `created_at`).
- **Why:** Portable across PostgreSQL (production/Neon) and H2 PostgreSQL-mode (fast offline tests without Docker) while keeping history immutable across config changes.
- **Trade-off:** Cannot run indexed SQL queries inside JSON fields; if analytics over past breakdowns becomes a requirement, migrating those columns to PostgreSQL `JSONB` is straightforward.

## 7. Stateless JWT + Single Env-Seeded Demo User
- **Decision:** No public sign-up endpoint; a single demo account is seeded on startup from `DEMO_USERNAME` / `DEMO_PASSWORD`. Sessions use stateless HS256 JWTs.
- **Why:** Simple, horizontally scalable, fits the assignment scope (reviewers log in once and test everything), and avoids storing server-side sessions in the DB.
- **Trade-off:** No refresh-token revocation list; mitigated by a reasonable expiration window (`24h` default).

## 8. `launch_year` Validation Rule (Flyway `V3`)
- **Decision:** Add a `launch_year` column to `bike_variants` via a new Flyway migration (`V3__add_launch_year.sql`, leaving `V1` and `V2` untouched). Reject any registration year earlier than `variant.launchYear` with HTTP `400` and `fieldErrors.registrationYear`.
- **Why:** Prevents impossible inputs (e.g., registering a 2022 Hunter 350 in 2010) while keeping `PricingEngine` pure Java and free of Spring/JPA dependencies—the catalog-aware check lives in `ValuationService`, and the frontend mirrors the rule for immediate feedback.
- **Generation nuance:** Long-running nameplates (`Classic 350`, `Bullet 350`, `Pulsar 150`, etc.) use their base India launch year (with `Bullet 350` clamped to the app's minimum `1990`) so valid older bikes aren't falsely rejected, while distinct generations (`SP 125`, `FZ-S FI V4`, `MT-15 V2`, `R15 V4`, `Apache RTR 160 4V`) use their generation launch year.

## 9. No Fallback `JWT_SECRET` in `application.yml`
- **Decision:** Require `JWT_SECRET` via environment variable with no default fallback in `application.yml` (tests supply a dedicated value in `application-test.yml`).
- **Why:** Prevents accidentally deploying production with a known, committed signing key.

## 10. Spring Boot 4.1.4 & Jackson 3 Notes
- Spring Boot 4.x uses Jackson 3 (`tools.jackson.databind.ObjectMapper`), which rejects omitted primitive `boolean` fields by default; `CreateValuationRequest` therefore uses boxed `Boolean` with safe defaults (`modified = false`, `rcAvailable = true`, `loanWithoutNoc = false`).
- `GlobalExceptionHandler` uses `@Order(Ordered.HIGHEST_PRECEDENCE)` so our RFC 9457 `ProblemDetail` response with `fieldErrors` takes priority over Spring Boot's default `ProblemDetailsExceptionHandler`.
- `V1__init.sql` uses standard SQL `TIMESTAMP WITH TIME ZONE` rather than PostgreSQL shorthand `TIMESTAMPTZ` for full H2 compatibility during offline tests.
