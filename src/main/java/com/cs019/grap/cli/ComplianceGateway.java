package com.cs019.grap.cli;

import com.cs019.grap.model.ComplianceDecision;
import com.cs019.grap.model.ComplianceVerdict;
import com.cs019.grap.model.Entity;
import com.cs019.grap.model.EntityStatus;
import com.cs019.grap.model.ExemptionCertificate;
import com.cs019.grap.model.GrapStage;
import com.cs019.grap.model.ViolationRecord;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Integration boundary between the CLI and the Compliance & Penalty engines.
 */
public interface ComplianceGateway {

    record ComplianceOutcome(ComplianceDecision decision, ViolationRecord recordedViolation) {}

    ComplianceOutcome evaluateAndRecord(
            Entity entity,
            GrapStage activeStage,
            String episodeId,
            LocalDateTime timestamp,
            String activity,
            List<ExemptionCertificate> exemptions
    );

    EntityStatus inspectForReinstatement(Entity entity, GrapStage activeStage, LocalDate date, boolean passed);

    List<ViolationRecord> getLedger(String entityId);

    static ComplianceGateway noOp() {
        return new ComplianceGateway() {
            @Override
            public ComplianceOutcome evaluateAndRecord(
                    Entity entity,
                    GrapStage activeStage,
                    String episodeId,
                    LocalDateTime timestamp,
                    String activity,
                    List<ExemptionCertificate> exemptions) {
                return new ComplianceOutcome(
                        new ComplianceDecision(ComplianceVerdict.ALLOWED, "NOOP", "Compliance engine not wired"),
                        null);
            }

            @Override
            public EntityStatus inspectForReinstatement(
                    Entity entity, GrapStage activeStage, LocalDate date, boolean passed) {
                return entity.getStatus();
            }

            @Override
            public List<ViolationRecord> getLedger(String entityId) {
                return List.of();
            }
        };
    }
}
