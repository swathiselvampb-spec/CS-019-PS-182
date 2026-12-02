# CS-019-PS-182 — Decision Log

> Keep this updated whenever a design or rule-interpretation choice is made. In the viva, each entry explains *why* the team chose this approach.

| ID | Date | Decision | Alternatives Considered | Rationale |
|---|---|---|---|---|
| **DL-01** | Week 1 | Use **Java 17+** with `java.time` (`LocalDate`, `LocalDateTime`) and `BigDecimal` / `long` for penalties | Python 3.10+ or `double` for currency | Strong compile-time typing for state machines and exact integer/rupee arithmetic without floating-point drift; `LocalDateTime` models the `08:00` activation and `72-hour` minimum cleanly. |
| **DL-02** | Week 1 | Evaluate compliance in strict order: `SEALED` → `National-Security Exemption` → `Stage-Specific Exemption` → `Cumulative Stage Rules` | Checking stage rules before exemptions or allowing exemptions to override `SEALED` | Brief explicitly mandates that an exemption never overrides `SEALED`, and national-security exemptions apply at all stages. |
| **DL-03** | Week 1 | Model GRAP stage transitions with a dedicated `StageEngine` holding `stageActivatedAt` (`LocalDateTime`) and `consecutiveLowDays` | Simple `Map<Region, Stage>` without timestamps | Required to enforce the `08:00` next-day activation, the `72-hour` minimum lock, and resetting the streak on missing bulletins (`BR-02`, `BR-04`, `BR-12`). |
| **DL-04** | Week 1 | Separate `Episode` lifecycle from `Entity.status` | Resetting `SEALED` automatically when an episode ends | `BR-11` requires violation counters to reset per episode while `SEALED` entities remain sealed until both stage revocation AND a passing inspection. |
| **DL-05** | Week 1 | Command-file driven CLI (`CommandProcessor`) with deterministic sorted output | Interactive REPL or hardcoded `main` | Brief specifies "Command-file driven; no UI" and exact output matching for automated grading. |
