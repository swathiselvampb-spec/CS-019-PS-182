package com.cs019.grap.cli;

import com.cs019.grap.cli.ComplianceGateway.ComplianceOutcome;
import com.cs019.grap.cli.StageGateway.StageSnapshot;
import com.cs019.grap.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class CommandProcessorTest {

    @Test
    void testRegistrationBulletinMissingCheckInspectAndLedger() {
        AtomicReference<DailyBulletin> lastBulletin = new AtomicReference<>();

        StageGateway stubStage = new StageGateway() {
            @Override
            public StageSnapshot processBulletin(DailyBulletin bulletin) {
                lastBulletin.set(bulletin);
                return new StageSnapshot(
                        bulletin.getRegionId(),
                        bulletin.getDate(),
                        GrapStage.STAGE_II,
                        "EP-NCR-001",
                        bulletin.isMissing() ? 0 : 1,
                        bulletin.isMissing());
            }

            @Override
            public StageSnapshot currentState(String regionId, LocalDateTime at) {
                return new StageSnapshot(regionId, at.toLocalDate(), GrapStage.STAGE_II, "EP-NCR-001", 0, false);
            }
        };

        ViolationRecord v2 = new ViolationRecord(
                "V-2", "SITE-1", "NCR", "EP-NCR-001",
                LocalDate.of(2026, 11, 3), "EARTHWORK", "BR-06", 1_000_000L, 2, EntityStatus.PENALISED);
        ViolationRecord v1 = new ViolationRecord(
                "V-1", "SITE-1", "NCR", "EP-NCR-001",
                LocalDate.of(2026, 11, 2), "EARTHWORK", "BR-06", 500_000L, 1, EntityStatus.WARNED);

        ComplianceGateway stubCompliance = new ComplianceGateway() {
            @Override
            public ComplianceOutcome evaluateAndRecord(
                    Entity entity, GrapStage activeStage, String episodeId,
                    LocalDateTime timestamp, String activity, List<ExemptionCertificate> exemptions) {
                return new ComplianceOutcome(
                        new ComplianceDecision(ComplianceVerdict.BANNED, "BR-06", "No earthwork in Stage II"),
                        v1);
            }

            @Override
            public EntityStatus inspectForReinstatement(
                    Entity entity, GrapStage activeStage, LocalDate date, boolean passed) {
                return passed ? EntityStatus.REINSTATED : entity.getStatus();
            }

            @Override
            public List<ViolationRecord> getLedger(String entityId) {
                // Intentionally unsorted to verify ReportFormatter deterministic sorting
                return List.of(v2, v1);
            }
        };

        CommandProcessor processor = new CommandProcessor(stubStage, stubCompliance);
        List<String> output = processor.processLines(List.of(
                "# Comment line should be ignored",
                "",
                "ADD_REGION NCR Delhi-NCR",
                "ADD_CONSTRUCTION SITE-1 NCR 25000 GENERAL true 75",
                "ADD_EXEMPTION EX-1 SITE-1 PUBLIC STAGE_I 2026-11-01 2026-11-05 false",
                "BULLETIN NCR 2026-11-02 350 360 355 340",
                "MISSING_BULLETIN NCR 2026-11-03",
                "CHECK SITE-1 2026-11-02T09:00 EARTHWORK",
                "INSPECT SITE-1 2026-11-06 true",
                "LEDGER SITE-1"
        ));

        assertTrue(lastBulletin.get().isMissing());
        assertEquals(350, lastBulletin.get().getObservedAqi());

        assertEquals(
                "STAGE_LOG 2026-11-02 NCR STAGE_II ep=EP-NCR-001 streak=1",
                output.get(0));
        assertEquals(
                "STAGE_LOG 2026-11-03 NCR STAGE_II ep=EP-NCR-001 streak=0 MISSING",
                output.get(1));
        assertEquals(
                "CHECK 2026-11-02T09:00 SITE-1 EARTHWORK -> BANNED [BR-06] No earthwork in Stage II | PENALTY=Rs 500,000 | STATUS=WARNED",
                output.get(2));
        assertEquals(
                "INSPECT 2026-11-06 SITE-1 passed=true -> STATUS=REINSTATED",
                output.get(3));
        assertEquals("LEDGER SITE-1", output.get(4));
        assertTrue(output.get(5).contains("#1"));
        assertTrue(output.get(6).contains("#2"));
        assertEquals("LEDGER_TOTAL SITE-1 count=2 total=Rs 1,500,000", output.get(7));
    }

    @Test
    void testValidationErrorsIncludeLineNumbers() {
        CommandProcessor processor = new CommandProcessor();

        IllegalArgumentException unknownRegion = assertThrows(
                IllegalArgumentException.class,
                () -> processor.processLines(List.of(
                        "ADD_CONSTRUCTION SITE-1 UNKNOWN_REG 500 GENERAL true 60"
                )));
        assertTrue(unknownRegion.getMessage().contains("line 1"));

        IllegalArgumentException invalidExemptionDates = assertThrows(
                IllegalArgumentException.class,
                () -> processor.processLines(List.of(
                        "ADD_REGION NCR Delhi-NCR",
                        "ADD_INDUSTRY IND-1 NCR PNG GENERAL",
                        "ADD_EXEMPTION EX-1 IND-1 PUBLIC STAGE_I 2026-11-10 2026-11-05 false"
                )));
        assertTrue(invalidExemptionDates.getMessage().contains("line 3"));

        IllegalArgumentException unknownCmd = assertThrows(
                IllegalArgumentException.class,
                () -> processor.processLines(List.of("BAD_CMD 1 2")));
        assertTrue(unknownCmd.getMessage().contains("line 1"));

        IllegalArgumentException badBool = assertThrows(
                IllegalArgumentException.class,
                () -> new CommandProcessor().processLines(List.of(
                        "ADD_REGION NCR Delhi-NCR",
                        "ADD_CONSTRUCTION SITE-1 NCR 500 GENERAL yes 60"
                )));
        assertTrue(badBool.getMessage().contains("line 2"));

        IllegalArgumentException extraTokens = assertThrows(
                IllegalArgumentException.class,
                () -> new CommandProcessor().processLines(List.of("ADD_REGION NCR Delhi NCR")));
        assertTrue(extraTokens.getMessage().contains("line 1"));

        IllegalArgumentException badDate = assertThrows(
                IllegalArgumentException.class,
                () -> new CommandProcessor().processLines(List.of(
                        "ADD_REGION NCR Delhi-NCR",
                        "MISSING_BULLETIN NCR 2026-99-99"
                )));
        assertTrue(badDate.getMessage().contains("line 2"));

        IllegalArgumentException duplicateEntity = assertThrows(
                IllegalArgumentException.class,
                () -> new CommandProcessor().processLines(List.of(
                        "ADD_REGION NCR Delhi-NCR",
                        "ADD_INDUSTRY IND-1 NCR PNG GENERAL",
                        "ADD_INDUSTRY IND-1 NCR ELECTRICITY DAIRY"
                )));
        assertTrue(duplicateEntity.getMessage().contains("line 3"));
    }

    @Test
    void testFleetIndustryExemptionMissingKeywordAndDateOnlyCheck() {
        AtomicReference<DailyBulletin> lastBulletin = new AtomicReference<>();
        StageGateway stubStage = new StageGateway() {
            @Override
            public StageSnapshot processBulletin(DailyBulletin bulletin) {
                lastBulletin.set(bulletin);
                return new StageSnapshot(
                        bulletin.getRegionId(),
                        bulletin.getDate(),
                        GrapStage.STAGE_I,
                        "EP-GGM-001",
                        0,
                        bulletin.isMissing());
            }

            @Override
            public StageSnapshot currentState(String regionId, LocalDateTime at) {
                return new StageSnapshot(regionId, at.toLocalDate(), GrapStage.STAGE_I, "EP-GGM-001", 0, false);
            }
        };

        ComplianceGateway stubCompliance = new ComplianceGateway() {
            @Override
            public ComplianceOutcome evaluateAndRecord(
                    Entity entity, GrapStage activeStage, String episodeId,
                    LocalDateTime timestamp, String activity, List<ExemptionCertificate> exemptions) {
                return new ComplianceOutcome(
                        new ComplianceDecision(ComplianceVerdict.ALLOWED, "BR-09", "National security exemption"),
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

        CommandProcessor processor = new CommandProcessor(stubStage, stubCompliance);
        List<String> output = processor.processLines(List.of(
                "ADD_REGION GGM Gurugram",
                "ADD_FLEET FL-1 GGM HEAVY_GOODS DIESEL BS_VI true",
                "ADD_INDUSTRY IND-1 GGM PNG PHARMA",
                "ADD_EXEMPTION EX-NS IND-1 DEFENCE NONE 2026-11-01 2026-11-10 true",
                "BULLETIN GGM 2026-11-01 250 260 270 280",
                "BULLETIN GGM 2026-11-02 MISSING",
                "CHECK IND-1 2026-11-02 OPERATION",
                "LEDGER FL-1"
        ));

        assertTrue(lastBulletin.get().isMissing());
        assertEquals(250, lastBulletin.get().getObservedAqi());
        assertEquals(1, processor.getRegions().size());
        assertEquals(2, processor.getEntities().size());
        assertEquals(1, processor.getExemptionsFor("IND-1").size());
        assertTrue(processor.getExemptionsFor("IND-1").get(0).nationalSecurity());

        assertEquals("STAGE_LOG 2026-11-01 GGM STAGE_I ep=EP-GGM-001 streak=0", output.get(0));
        assertEquals("STAGE_LOG 2026-11-02 GGM STAGE_I ep=EP-GGM-001 streak=0 MISSING", output.get(1));
        assertEquals(
                "CHECK 2026-11-02T09:00 IND-1 OPERATION -> ALLOWED [BR-09] National security exemption",
                output.get(2));
        assertEquals("LEDGER FL-1", output.get(3));
        assertEquals("LEDGER_TOTAL FL-1 count=0 total=Rs 0", output.get(4));
    }
}
