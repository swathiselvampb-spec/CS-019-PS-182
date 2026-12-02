# Module Ownership — Team CS-019 (3 Members)

Every member owns a distinct, testable module and must be able to explain and live-modify any business rule inside their module during the viva.

---

## Swathi  — Domain Models, Ingestion & CLI / Reporting
**Packages:** `com.cs019.grap.model`, `com.cs019.grap.cli`  
**Owns:**
- Core domain entities: `Region`, `GrapStage`, `DailyBulletin`, `Entity` (`ConstructionSite`, `Fleet`, `Industry`), `ExemptionCertificate`, `ViolationRecord`, `ComplianceDecision`
- Command-file parser (`CommandProcessor`) and input validation
- Output formatting: per-region daily stage log, query responses (`ALLOWED` / `RESTRICTED` / `BANNED` + `RuleID`), and per-entity violation ledger
**Business Rules Owned:** `BR-01` (stage bands & boundary mapping), input schema validation, deterministic reporting.  
**Viva Live-Change Readiness:** Add a new entity attribute, adjust AQI band boundaries, or add a new command/report column.

---

## Akshat Tiwari — GRAP Stage State Machine, Hysteresis & Forecast Engine
**Packages:** `com.cs019.grap.stage`  
**Owns:**
- `StageEngine` & `RegionStageState`
- Observed AQI escalation (`08:00` next-day activation, multi-band jumps)
- 3-day forecast pre-emption (`+1` stage cap above observed-band stage)
- Hysteresis de-escalation (`lowerThreshold - 20` for 3 consecutive days, 1 step down at a time, 72-hour minimum lock)
- Missing bulletin carry-forward & streak reset
- Episode start/end tracking
**Business Rules Owned:** `BR-02`, `BR-03`, `BR-04`, `BR-11` (episode lifecycle), `BR-12` (missing data).  
**Viva Live-Change Readiness:** Change hysteresis buffer (`-20` → `-25`), change 72h minimum to 48h/96h, or adjust forecast pre-emption window.

---

## Daksha — Compliance Evaluator, Exemptions & Penalty/Violation Engine
**Packages:** `com.cs019.grap.compliance`, `com.cs019.grap.penalty`  
**Owns:**
- `ComplianceEvaluator`: strict precedence (`SEALED` → `National Security` → `ExemptionCertificate` → Cumulative Stage Rules `I..IV`)
- Sector-specific rules for Construction (`BR-06`), Vehicles/Fleets (`BR-07`), and Industry (`BR-08`)
- `PenaltyEngine`: violation recording, 1× / 2× escalation, `3rd violation -> SEALED`, episode counter reset, and inspection-based reinstatement (`SEALED -> REINSTATED -> ACTIVE`)
**Business Rules Owned:** `BR-05`, `BR-06`, `BR-07`, `BR-08`, `BR-09`, `BR-10`, `BR-11` (reinstatement).  
**Viva Live-Change Readiness:** Modify penalty rates, add a new exempted sector, change Stage III/IV construction or vehicle rules, or tweak reinstatement conditions.
