# CS-019-PS-182 — Design Document
**Problem Statement:** S-182 · GRAP Air-Quality Stage Compliance Engine with Hysteresis and Exemptions  
**Team ID:** CS-019 (3 Members)  
**Language:** Java 17+  
**Repository:** `CS-019-PS-182`

---

## 1. Business Rules Registry

| Rule ID | Category | Rule Summary & Exact Logic |
|---|---|---|
| **BR-01** | Stage Bands | Observed 4 pm AQI bands: `0–200` → `NONE`, `201–300` → `STAGE_I`, `301–400` → `STAGE_II`, `401–450` → `STAGE_III`, `> 450` (451+) → `STAGE_IV`. |
| **BR-02** | Escalation & Timing | A higher band observed today takes effect from **08:00 the next day**. Multi-band jumps are allowed (e.g., `NONE` → `STAGE_III`). |
| **BR-03** | Forecast Pre-emption | If the forecast AQI for **both** of the next 2 days falls in a higher band than the current observed-band stage, the stage may be raised in advance, **only by +1 stage** above the current observed-band stage (effective 08:00 next day). |
| **BR-04** | Hysteresis & 72h Minimum | A stage is revoked only after observed AQI stays `<= (lowerThreshold - 20)` for **3 consecutive days**: `STAGE_IV <= 430`, `STAGE_III <= 380`, `STAGE_II <= 280`, `STAGE_I <= 180`. De-escalation is **one stage at a time**, and every stage once invoked lasts **at least 72 hours** (3 full days from activation). |
| **BR-05** | Cumulative Restrictions | Every stage enforces all restrictions of lower stages plus its own (`STAGE_IV` ⊇ `STAGE_III` ⊇ `STAGE_II` ⊇ `STAGE_I`). |
| **BR-06** | Construction Rules | **Stage I:** Sites `>= 500 sq m` must be dust-portal registered with score `>= 60` (`BANNED`/`RESTRICTED` otherwise). **Stage II:** No earthwork, excavation, or open demolition (`BANNED`). **Stage III:** All C&D `BANNED` except linear public projects (metro, rail, highways), hospitals, and national-security works. **Stage IV:** Linear public projects also `BANNED` (hospitals & national-security still permitted if otherwise compliant). |
| **BR-07** | Vehicle / Fleet Rules | **Stage III:** BS-III petrol and BS-IV diesel light vehicles `BANNED`. **Stage IV:** Diesel medium and heavy goods vehicles `BANNED`, except BS-VI, CNG, electric, and `essential-goods` carriers. |
| **BR-08** | Industry Rules | **Stage II:** Diesel generator (DG) sets `BANNED` except for emergency services. **Stage III:** Units on non-approved fuels shut (`BANNED`). **Stage IV:** All units not on PNG or electricity shut (`BANNED`), except `dairy`, `pharma`, and `power generation`. |
| **BR-09** | Exemption Precedence | Evaluation order: **(1) SEALED status** (never overridden by exemption) → **(2) National-security exemption** (applies at all stages if valid on date) → **(3) Valid exemption certificate** (overrides only listed stages and only while `validFrom <= date <= validTo`) → **(4) Stage restrictions**. |
| **BR-10** | Penalties | Base daily/event penalty: Construction `< 20,000 sq m` = ₹50,000/day, `>= 20,000 sq m` = ₹5,00,000/day; Fleet = ₹20,000/vehicle-entry; Industry = ₹1,00,000/day. **1st violation** in episode: 1× rate (`WARNED`/`PENALISED`); **2nd violation** in same episode: **2× rate** (`PENALISED`); **3rd violation**: triggers **`SEALED`** (plus 2×/applicable penalty). |
| **BR-11** | Episodes & Reinstatement | An episode starts when a region transitions from `NONE` to any active stage, and ends when it returns to `NONE`. Violation counters reset per episode, **but `SEALED` entities remain `SEALED`** until the stage is revoked AND an inspection passes (`REINSTATED` → `ACTIVE`). |
| **BR-12** | Missing Data | A missing bulletin day carries forward the previous day's observed AQI for stage decisions, **and breaks any consecutive-day de-escalation count** (resets streak to 0). |

---

## 2. Core Entities & Relationships

```
Region (regionId, name)
 ├── DailyBulletin (date, observedAqi, forecastDay1, forecastDay2, forecastDay3, isMissing)
 ├── RegionStageState (currentStage, stageActivatedAt, consecutiveLowDays, currentEpisodeId)
 └── Episode (episodeId, regionId, startDate, endDate)

Entity (abstract: entityId, regionId, status: ACTIVE|WARNED|PENALISED|SEALED|REINSTATED)
 ├── ConstructionSite (areaSqM, projectType, dustPortalRegistered, dustPortalScore)
 ├── Fleet (vehicleClass, fuelType, emissionNorm, essentialGoods)
 └── Industry (fuelType, sector, emergencyService)

ExemptionCertificate (certId, entityId, category, applicableStages, validFrom, validTo, isNationalSecurity)
ViolationRecord (violationId, entityId, regionId, episodeId, date, activity, ruleId, penaltyAmount, violationNumberInEpisode)
```

---

## 3. State Diagrams

### 3.1 GRAP Stage State Machine (Per Region)
```
          observed > 200 (or 2-day forecast > 200)
  [NONE] ──────────────────────────────────────────► [STAGE_I] ◄──┐
    ▲                                                    │        │ 3 consec <= 280
    │ 3 consec <= 180 & >=72h                            ▼        │ & >=72h
    └─────────────────────────────────────────────── [STAGE_II] ◄─┤
       (multi-band escalation jumps allowed:             │        │ 3 consec <= 380
        e.g. NONE -> STAGE_III or STAGE_IV)              ▼        │ & >=72h
                                                    [STAGE_III] ◄─┤
                                                         │        │ 3 consec <= 430
                                                         ▼        │ & >=72h
                                                    [STAGE_IV] ───┘
```
- **Escalation:** Effective `08:00` next day. Multi-band jumps allowed on observed AQI; forecast pre-emption capped at `+1` above observed-band stage.
- **De-escalation:** Strictly 1 stage at a time, only if `elapsedHours >= 72` AND `consecutiveLowDays >= 3`.

### 3.2 Entity Compliance Status State Machine
```
  [ACTIVE] ──(1st violation)──► [WARNED / PENALISED] ──(2nd violation, 2x)──► [PENALISED] ──(3rd violation)──► [SEALED]
     ▲                                                                                                            │
     └──────────────────────────────(stage revoked + inspection passed)──── [REINSTATED] ◄────────────────────────┘
```

---

## 4. Explicit Edge Cases Covered
1. **Boundary AQI values (`300`, `301`, `450`, `451`)**: `300` → `STAGE_I`, `301` → `STAGE_II`, `450` → `STAGE_III`, `451` → `STAGE_IV`.
2. **2-day dip then rise**: Consecutive low-day counter resets to `0` when AQI rises above hysteresis threshold on day 3.
3. **72-hour minimum lock**: Even if 3 consecutive low days occur before 72 hours have elapsed from stage activation, de-escalation waits until the 72-hour window completes.
4. **Forecast Stage IV vs Observed Stage II**: Pre-emption raises stage by at most `+1` above observed-band stage → `STAGE_III` (not `STAGE_IV`).
5. **Exemption expiring at midnight**: Valid on `validTo` (`<= validTo`), invalid at `00:00` of `validTo + 1 day`.
6. **Linear metro project**: `ALLOWED` under `STAGE_III` (if Stage I dust-portal & Stage II activity rules pass), `BANNED` under `STAGE_IV`.
7. **Missing bulletin on day 3 of de-escalation**: Previous AQI carried forward, but de-escalation streak resets to `0`.
