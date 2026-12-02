package com.cs019.grap.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelTest {

    @Test
    void testObservedAqiExactBoundaries() {
        assertEquals(GrapStage.NONE, GrapStage.fromObservedAqi(200));
        assertEquals(GrapStage.STAGE_I, GrapStage.fromObservedAqi(201));
        assertEquals(GrapStage.STAGE_I, GrapStage.fromObservedAqi(300));
        assertEquals(GrapStage.STAGE_II, GrapStage.fromObservedAqi(301));
        assertEquals(GrapStage.STAGE_II, GrapStage.fromObservedAqi(400));
        assertEquals(GrapStage.STAGE_III, GrapStage.fromObservedAqi(401));
        assertEquals(GrapStage.STAGE_III, GrapStage.fromObservedAqi(450));
        assertEquals(GrapStage.STAGE_IV, GrapStage.fromObservedAqi(451));
    }

    @Test
    void testHysteresisThresholds() {
        assertEquals(0, GrapStage.NONE.getHysteresisThreshold());
        assertEquals(180, GrapStage.STAGE_I.getHysteresisThreshold());
        assertEquals(280, GrapStage.STAGE_II.getHysteresisThreshold());
        assertEquals(380, GrapStage.STAGE_III.getHysteresisThreshold());
        assertEquals(430, GrapStage.STAGE_IV.getHysteresisThreshold());
    }

    @Test
    void testExemptionValidityAndMidnightExpiry() {
        ExemptionCertificate cert = new ExemptionCertificate(
                "EX-01", "SITE-1", "PUBLIC",
                EnumSet.of(GrapStage.STAGE_I, GrapStage.STAGE_II),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 3), false);

        assertTrue(cert.appliesTo(GrapStage.STAGE_II, LocalDate.of(2026, 11, 3)));
        assertFalse(cert.appliesTo(GrapStage.STAGE_III, LocalDate.of(2026, 11, 3)));
        assertFalse(cert.appliesTo(GrapStage.STAGE_II, LocalDate.of(2026, 11, 4)));
    }

    @Test
    void testBasePenaltiesAndEpisodeSync() {
        ConstructionSite small = new ConstructionSite("C1", "NCR", 19_999, ConstructionSite.ProjectType.GENERAL, true, 70);
        ConstructionSite large = new ConstructionSite("C2", "NCR", 20_000, ConstructionSite.ProjectType.GENERAL, true, 70);
        Fleet fleet = new Fleet("F1", "NCR", Fleet.VehicleClass.LIGHT, Fleet.FuelType.DIESEL, Fleet.EmissionNorm.BS_IV, false);
        Industry ind = new Industry("I1", "NCR", Industry.FuelType.PNG, Industry.Sector.GENERAL);

        assertEquals(50_000L, small.basePenaltyAmount());
        assertEquals(500_000L, large.basePenaltyAmount());
        assertEquals(20_000L, fleet.basePenaltyAmount());
        assertEquals(100_000L, ind.basePenaltyAmount());

        // Sealed entity keeps SEALED status even when a new episode starts
        small.setStatus(EntityStatus.SEALED);
        small.syncEpisode("EP-NCR-002");
        assertEquals(EntityStatus.SEALED, small.getStatus());
        assertEquals(0, small.getViolationCountInEpisode());
    }
}