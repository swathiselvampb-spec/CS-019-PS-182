package com.cs019.grap.model;

import java.time.LocalDate;

/**
 * Immutable ledger entry for a recorded violation (BR-10, BR-11).
 */
public record ViolationRecord(
        String violationId,
        String entityId,
        String regionId,
        String episodeId,
        LocalDate date,
        String activity,
        String ruleId,
        long penaltyAmount,
        int violationNumberInEpisode,
        EntityStatus resultingStatus
) {
    @Override
    public String toString() {
        return String.format("%s | %s | ep=%s | #%d | %s | %s | Rs %,d | %s",
                date, entityId, episodeId, violationNumberInEpisode, activity, ruleId, penaltyAmount, resultingStatus);
    }
}