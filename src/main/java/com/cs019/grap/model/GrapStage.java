package com.cs019.grap.model;

/**
 * GRAP stages with observed AQI bands (BR-01) and hysteresis revocation thresholds (BR-04).
 */
public enum GrapStage {
    NONE(0, 0, 200),
    STAGE_I(1, 201, 300),
    STAGE_II(2, 301, 400),
    STAGE_III(3, 401, 450),
    STAGE_IV(4, 451, Integer.MAX_VALUE);

    private final int level;
    private final int lowerThreshold;
    private final int upperThreshold;

    GrapStage(int level, int lowerThreshold, int upperThreshold) {
        this.level = level;
        this.lowerThreshold = lowerThreshold;
        this.upperThreshold = upperThreshold;
    }

    public int getLevel() {
        return level;
    }

    public int getLowerThreshold() {
        return lowerThreshold;
    }

    public int getUpperThreshold() {
        return upperThreshold;
    }

    /**
     * Hysteresis threshold: (lowerThreshold - 1) - 20 (BR-04).
     * STAGE_IV -> 430, STAGE_III -> 380, STAGE_II -> 280, STAGE_I -> 180.
     */
    public int getHysteresisThreshold() {
        if (this == NONE) {
            return 0;
        }
        return (lowerThreshold - 1) - 20;
    }

    public boolean isAtLeast(GrapStage other) {
        return this.level >= other.level;
    }

    public GrapStage nextStage() {
        return switch (this) {
            case NONE -> STAGE_I;
            case STAGE_I -> STAGE_II;
            case STAGE_II -> STAGE_III;
            case STAGE_III, STAGE_IV -> STAGE_IV;
        };
    }

    public GrapStage previousStage() {
        return switch (this) {
            case NONE, STAGE_I -> NONE;
            case STAGE_II -> STAGE_I;
            case STAGE_III -> STAGE_II;
            case STAGE_IV -> STAGE_III;
        };
    }

    /**
     * Maps observed 4 pm AQI to GRAP stage (BR-01).
     */
    public static GrapStage fromObservedAqi(int aqi) {
        if (aqi <= 200) {
            return NONE;
        } else if (aqi <= 300) {
            return STAGE_I;
        } else if (aqi <= 400) {
            return STAGE_II;
        } else if (aqi <= 450) {
            return STAGE_III;
        } else {
            return STAGE_IV;
        }
    }
}