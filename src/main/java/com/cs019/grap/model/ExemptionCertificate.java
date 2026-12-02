package com.cs019.grap.model;

import java.time.LocalDate;
import java.util.Set;

/**
 * Exemption certificate granted to an entity for specific GRAP stages and validity dates (BR-09).
 */
public record ExemptionCertificate(
        String certId,
        String entityId,
        String category,
        Set<GrapStage> applicableStages,
        LocalDate validFrom,
        LocalDate validTo,
        boolean nationalSecurity
) {
    public boolean isValidOn(LocalDate date) {
        return !date.isBefore(validFrom) && !date.isAfter(validTo);
    }

    public boolean appliesTo(GrapStage stage, LocalDate date) {
        if (!isValidOn(date)) {
            return false;
        }
        return nationalSecurity || applicableStages.contains(stage);
    }
}