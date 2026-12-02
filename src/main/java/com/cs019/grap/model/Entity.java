package com.cs019.grap.model;

import java.util.Objects;

/**
 * Base class for regulated entities (ConstructionSite, Fleet, Industry).
 */
public abstract class Entity {
    private final String entityId;
    private final String regionId;
    private EntityStatus status;
    private String activeEpisodeId;
    private int violationCountInEpisode;

    protected Entity(String entityId, String regionId) {
        this.entityId = Objects.requireNonNull(entityId, "entityId must not be null");
        this.regionId = Objects.requireNonNull(regionId, "regionId must not be null");
        this.status = EntityStatus.ACTIVE;
        this.violationCountInEpisode = 0;
    }

    public String getEntityId() {
        return entityId;
    }

    public String getRegionId() {
        return regionId;
    }

    public EntityStatus getStatus() {
        return status;
    }

    public void setStatus(EntityStatus status) {
        this.status = status;
    }

    public String getActiveEpisodeId() {
        return activeEpisodeId;
    }

    public int getViolationCountInEpisode() {
        return violationCountInEpisode;
    }

    /**
     * Resets violation counter when a new episode starts, while preserving SEALED status (BR-11).
     */
    public void syncEpisode(String episodeId) {
        if (!Objects.equals(this.activeEpisodeId, episodeId)) {
            this.activeEpisodeId = episodeId;
            this.violationCountInEpisode = 0;
            if (this.status == EntityStatus.WARNED
                    || this.status == EntityStatus.PENALISED
                    || this.status == EntityStatus.REINSTATED) {
                this.status = EntityStatus.ACTIVE;
            }
        }
    }

    public int incrementViolationCount() {
        this.violationCountInEpisode++;
        return this.violationCountInEpisode;
    }

    public abstract long basePenaltyAmount();
}