package com.cs019.grap.cli;

import com.cs019.grap.model.DailyBulletin;
import com.cs019.grap.model.GrapStage;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Integration boundary between the CLI and the GRAP stage state machine (com.cs019.grap.stage).
 */
public interface StageGateway {

    record StageSnapshot(
            String regionId,
            LocalDate date,
            GrapStage activeStage,
            String episodeId,
            int consecutiveLowDays,
            boolean missingBulletin
    ) {}

    StageSnapshot processBulletin(DailyBulletin bulletin);

    StageSnapshot currentState(String regionId, LocalDateTime at);

    static StageGateway noOp() {
        return new StageGateway() {
            @Override
            public StageSnapshot processBulletin(DailyBulletin bulletin) {
                return new StageSnapshot(
                        bulletin.getRegionId(),
                        bulletin.getDate(),
                        GrapStage.fromObservedAqi(bulletin.getObservedAqi()),
                        "NONE",
                        0,
                        bulletin.isMissing());
            }

            @Override
            public StageSnapshot currentState(String regionId, LocalDateTime at) {
                return new StageSnapshot(regionId, at.toLocalDate(), GrapStage.NONE, "NONE", 0, false);
            }
        };
    }
}
