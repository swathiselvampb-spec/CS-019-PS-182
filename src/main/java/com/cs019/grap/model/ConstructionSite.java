package com.cs019.grap.model;

/**
 * Construction site entity (BR-06, BR-10).
 */
public class ConstructionSite extends Entity {
    public enum ProjectType {
        GENERAL,
        LINEAR_PUBLIC,      // metro, rail, highways
        HOSPITAL,
        NATIONAL_SECURITY
    }

    private final double areaSqM;
    private final ProjectType projectType;
    private final boolean dustPortalRegistered;
    private final int dustPortalScore;

    public ConstructionSite(String entityId, String regionId, double areaSqM,
                            ProjectType projectType, boolean dustPortalRegistered, int dustPortalScore) {
        super(entityId, regionId);
        this.areaSqM = areaSqM;
        this.projectType = projectType;
        this.dustPortalRegistered = dustPortalRegistered;
        this.dustPortalScore = dustPortalScore;
    }

    public double getAreaSqM() {
        return areaSqM;
    }

    public ProjectType getProjectType() {
        return projectType;
    }

    public boolean isDustPortalRegistered() {
        return dustPortalRegistered;
    }

    public int getDustPortalScore() {
        return dustPortalScore;
    }

    @Override
    public long basePenaltyAmount() {
        return areaSqM < 20_000.0 ? 50_000L : 500_000L;
    }
}