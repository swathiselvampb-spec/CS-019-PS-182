package com.cs019.grap.cli;

import com.cs019.grap.cli.ComplianceGateway.ComplianceOutcome;
import com.cs019.grap.cli.StageGateway.StageSnapshot;
import com.cs019.grap.model.EntityStatus;
import com.cs019.grap.model.ViolationRecord;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Deterministic output formatter for stage logs, compliance queries, and violation ledgers (DL-05).
 */
public final class ReportFormatter {

    private static final Comparator<ViolationRecord> LEDGER_ORDER =
            Comparator.comparing(ViolationRecord::date)
                    .thenComparingInt(ViolationRecord::violationNumberInEpisode)
                    .thenComparing(ViolationRecord::violationId);

    private ReportFormatter() {}

    public static String formatStageLog(StageSnapshot snapshot) {
        String missingTag = snapshot.missingBulletin() ? " MISSING" : "";
        return String.format(
                Locale.ROOT,
                "STAGE_LOG %s %s %s ep=%s streak=%d%s",
                snapshot.date(),
                snapshot.regionId(),
                snapshot.activeStage(),
                snapshot.episodeId(),
                snapshot.consecutiveLowDays(),
                missingTag);
    }

    public static String formatCheckResult(
            String entityId, LocalDateTime timestamp, String activity, ComplianceOutcome outcome) {
        StringBuilder sb = new StringBuilder();
        sb.append("CHECK ")
                .append(timestamp)
                .append(' ')
                .append(entityId)
                .append(' ')
                .append(activity)
                .append(" -> ")
                .append(outcome.decision());
        ViolationRecord violation = outcome.recordedViolation();
        if (violation != null) {
            sb.append(String.format(
                    Locale.ROOT,
                    " | PENALTY=Rs %,d | STATUS=%s",
                    violation.penaltyAmount(),
                    violation.resultingStatus()));
        }
        return sb.toString();
    }

    public static String formatInspectionResult(
            String entityId, LocalDate date, boolean passed, EntityStatus resultingStatus) {
        return String.format(
                Locale.ROOT,
                "INSPECT %s %s passed=%s -> STATUS=%s",
                date,
                entityId,
                passed,
                resultingStatus);
    }

    public static List<String> formatLedger(String entityId, List<ViolationRecord> records) {
        List<ViolationRecord> sorted = new ArrayList<>(records);
        sorted.sort(LEDGER_ORDER);

        List<String> lines = new ArrayList<>(sorted.size() + 2);
        lines.add("LEDGER " + entityId);
        long totalPenalty = 0L;
        for (ViolationRecord record : sorted) {
            lines.add("  " + record);
            totalPenalty += record.penaltyAmount();
        }
        lines.add(String.format(
                Locale.ROOT,
                "LEDGER_TOTAL %s count=%d total=Rs %,d",
                entityId,
                sorted.size(),
                totalPenalty));
        return lines;
    }
}
