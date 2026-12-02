# CS-019-PS-182 — GRAP Air-Quality Stage Compliance Engine

**Problem Statement:** S-182 · GRAP Air-Quality Stage Compliance Engine with Hysteresis and Exemptions  
**Team:** CS-019 (3 Members)  
**Language:** Java 17+ (Maven)

## Project Structure

```
├── docs/
│   ├── DESIGN.md              # Business rules BR-01..BR-12, entities, state diagrams, edge cases
│   ├── DECISION_LOG.md        # Architecture & rule-interpretation decisions for viva
│   └── MODULE_OWNERSHIP.md    # 3-member module split & viva ownership
├── src/main/java/com/cs019/grap/
│   ├── model/                 # [Member 1] Domain entities, enums, bulletins, exemptions, violations
│   ├── cli/                   # [Member 1] Command-file processor & deterministic reporting
│   ├── stage/                 # [Member 2] GRAP stage state machine, hysteresis, forecast, episodes
│   ├── compliance/            # [Member 3] Compliance evaluator, exemption precedence, sector rules
│   └── penalty/               # [Member 3] Escalating penalty ledger & SEALED/REINSTATED lifecycle
├── src/test/java/com/cs019/grap/
│   └── ...                    # JUnit 5 unit & edge-case tests
└── data/
    └── sample_commands.txt    # Sample command-file input
```

## Build & Run

```bash
# Run all unit tests
mvn test

# Run the command-file CLI
mvn -q compile exec:java -Dexec.mainClass="com.cs019.grap.cli.Main" -Dexec.args="data/sample_commands.txt"
```
