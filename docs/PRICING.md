# Pricing Methodology (`v1.0`)

BikeValue uses a deterministic, explainable rule-based pricing engine implemented in pure Java (`com.bikevalue.pricing.PricingEngine`) with `BigDecimal` arithmetic and an injected `Clock`.

> **Disclaimer:** Ex-showroom reference prices in the catalog are `illustrative` placeholders, and all rule weights are heuristic assignment values—not live dealer quotes or empirical market regressions.

---

## Factors

### Starter Factors (from the Assignment Brief)
- **Make / Model / Variant (MMV):** Determines the reference ex-showroom price, engine category (`COMMUTER`, `STREET`, `SPORTS`, `CRUISER`), expected annual KM, and `launch_year` validation bound.
- **Registration year (and optional month):** Establishes the exact age in months and prevents impossible pre-launch registrations.
- **Bike age:** Drives the piecewise depreciation curve `R` (and the 15+ year re-registration/fitness penalty).
- **KM driven:** Measures real usage intensity relative to category expectations.
- **Number of owners:** Proxies wear variance, maintenance consistency, and buyer perception of resale risk.

### BikeValue Additions (with One-Line Reason)
- **Engine condition:** Mechanical health is the single largest post-depreciation cost risk for a used motorcycle buyer.
- **Exterior condition:** Body panels, paint, and frame cosmetics heavily shape visual appeal and refurbishment cost.
- **Tyres:** Worn tyres represent an immediate, predictable out-of-pocket safety expense after purchase.
- **Battery:** A weak battery causes starting issues and requires near-term replacement.
- **Service history:** Verifiable maintenance records reduce mechanical uncertainty and boost buyer trust.
- **Accident history:** Past collisions affect structural integrity, alignment, and resale desirability.
- **Insurance status:** Valid insurance avoids immediate renewal cost and legal exposure during transfer.
- **Usage type (Personal / Commercial):** Commercial riding typically involves heavier duty cycles and faster wear.
- **Modifications:** Non-stock exhaust, electrical, or structural mods narrow the buyer pool and complicate inspections.
- **RC availability:** Missing original Registration Certificate creates major ownership-transfer and legal risk.
- **Active loan without NOC:** Pending hypothecation blocks clean title transfer until cleared.
- **Other-state registration:** Cross-state bikes require NOC/re-registration paperwork and road-tax hurdles.
- **Age 15+ years:** Older motorcycles trigger fitness/re-registration renewal requirements and steeper market discounts.
- **City tier (1 / 2 / 3):** Reflects higher urban resale demand and liquidity in larger metro markets.
- **Brand demand:** Captures broad Indian resale liquidity differences across popular manufacturers.

---

## 1. Age & Depreciation

- `P` = current ex-showroom price of the selected variant.
- Effective registration month = user-supplied month, or **June (6)** if omitted.
- `m = max(0, YearMonth(today) - YearMonth(regYear, effectiveMonth))` in months.

Remaining fraction `R`:

| Age | Formula / Rate |
|---|---|
| `m <= 12` months | Linear: `R = 0.95 - 0.10 * (m / 12)` (95% at 0 mo → 85% at 12 mo) |
| Year 2 (months 13–24) | Compound **10%** (partial years pro-rated linearly within the year) |
| Year 3 (months 25–36) | Compound **9%** (pro-rated) |
| Years 4–5 (months 37–60) | Compound **8%/yr** (pro-rated) |
| Year 6+ (months 61+) | Compound **6%/yr** (pro-rated) |

Base depreciated value:

$$A = \max(P \times R,\; 0.15 \times P)$$

---

## 2. Additive Adjustments (% of `A`, summed — not compounded)

### KM Usage Ratio

$$\text{kmRatio} = \frac{\text{kmDriven}}{\text{annualKm} \times \frac{\max(m, 6)}{12}}$$

Expected annual KM by category:
- `COMMUTER`: **9,000 km/yr**
- `STREET`: **8,000 km/yr**
- `SPORTS` / `CRUISER`: **7,000 km/yr**

| KM Ratio | Adjustment |
|---|---|
| `<= 0.5` | `+5%` |
| `<= 0.8` | `+2%` |
| `<= 1.2` | `0%` |
| `<= 1.5` | `-5%` |
| `<= 2.0` | `-10%` |
| `> 2.0` | `-15%` |

### All Other Factors

| Factor | Values & Weights |
|---|---|
| Owners | 1: `0%`, 2: `-5%`, 3: `-10%`, 4+: `-15%` |
| Engine condition | Excellent `+5%`, Good `+2%`, Average `-5%`, Poor `-15%` |
| Exterior condition | Excellent `+2%`, Good `0%`, Average `-3%`, Poor `-8%` |
| Tyres | New `+2%`, Good `0%`, Replace `-3%` |
| Battery | Good `+1%`, Average `0%`, Replace `-2%` |
| Service history | Complete `+3%`, Partial `0%`, None `-4%` |
| Accident history | None `0%`, Minor `-5%`, Major `-15%`, Unknown `-3%` |
| Insurance | Valid `+1%`, Expired `-2%` |
| Usage | Personal `0%`, Commercial `-8%` |
| Modified | Stock `0%`, Modified `-3%` |
| RC available | Yes `0%`, No `-10%` |
| Loan without NOC | No `0%`, Yes `-3%` |
| Registration state | Same state `0%`, Other state `-4%` |
| Age 15+ years (`m >= 180`) | `-15%` |
| City tier | Tier 1 `+2%`, Tier 2 `0%`, Tier 3 `-2%` |
| Brand demand | Royal Enfield `+3%`, Honda `+2%`, Hero `+2%`, KTM `-2%`, others `0%` |

---

## 3. Cap, Floor & Rounding

1. **Clamp sum:** `S = clamp(sumOfAdjustments, -40, +12)`
2. **Minimum value floor:** `V = max(A * (1 + S / 100), 0.10 * P)`
3. **Market price:** `M = roundToNearest500(V, HALF_UP)`
4. **Derived prices** (each rounded to nearest ₹500, `HALF_UP`):
   - Buy price: `0.93 * M`
   - Sell price: `1.05 * M`
   - Quick sale: `0.90 * M`
   - Negotiation range: `buy` to `sell`

> **Multiplier assumption:** The **buy (`93%`)**, **sell (`105%`)**, and **quick-sale (`90%`)** multipliers are illustrative heuristic assumptions meant to model a realistic negotiation band around the midpoint `M`—they are **not** derived from empirical market transaction data.

Every breakdown includes explicit lines for `Depreciation`, each of the 17 adjustments, `Adjustment cap` (when clamped), `Minimum value floor` (when applied), and `Rounding` (reconciled so `P + sum(line.rupeeImpact) == M` exactly).

---

## 4. Confidence Score

Starts at **100** (clamped to `[0, 100]`):

| Condition | Penalty |
|---|---|
| Service history Partial / None | `-8` / `-15` |
| Accident history Unknown | `-15` |
| No RC available | `-25` |
| 3+ owners | `-10` |
| Registration month missing | `-5` |
| Age over 10 years (`m > 120`) | `-15` |
| KM ratio `< 0.2` or `> 2.5` | `-20` |
| Modified | `-5` |

Levels: **High** (`>= 80`), **Medium** (`60–79`), **Low** (`< 60`).

---

## 5. Worked Golden Examples

Common inputs: `P = ₹80,000`, Hero Commuter, today `2026-06-15`, registered June 2023 (`m = 36`, `R = 0.69615`, `A = ₹55,692.00`), same state, RC yes, no loan.

### Example 1 — Typical 3-year commuter
- Inputs: Tier-2 city, 40,000 km (`ratio = 1.481` → `-5%`), 2 owners (`-5%`), engine Good (`+2%`), exterior Good (`0%`), tyres Good (`0%`), battery Average (`0%`), service Partial (`0%`), accident None (`0%`), insurance Valid (`+1%`), Personal (`0%`), stock (`0%`), Hero (`+2%`).
- Sum `S = -5%` (not clamped) → `V = ₹52,907.40`
- **Market `M = ₹53,000`** | Buy `₹49,500` | Sell `₹55,500` | Quick `₹47,500`
- **Confidence:** `100 - 8 (partial service) = 92` (**HIGH**)

### Example 2 — Heavily worn commuter (negative cap)
- Inputs: Tier-3 city (`-2%`), 60,000 km (`ratio = 2.222` → `-15%`), 4+ owners (`-15%`), engine Poor (`-15%`), exterior Poor (`-8%`), tyres Replace (`-3%`), battery Replace (`-2%`), service None (`-4%`), accident Major (`-15%`), insurance Expired (`-2%`), Commercial (`-8%`), modified (`-3%`), Hero (`+2%`).
- Raw sum `-90%` → **clamped to `S = -40%`** (`Adjustment cap` line adds `+50%`) → `V = ₹33,415.20`
- **Market `M = ₹33,500`** | Buy `₹31,000` | Sell `₹35,000` | Quick `₹30,000`
- **Confidence:** `100 - 15 (no service) - 10 (4+ owners) - 5 (modified) = 70` (**MEDIUM**)
