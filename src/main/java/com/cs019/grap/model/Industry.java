package com.cs019.grap.model;

/**
 * Industrial unit entity (BR-08, BR-10).
 */
public class Industry extends Entity {
    public enum FuelType {
        PNG,
        ELECTRICITY,
        APPROVED_BIOMASS,
        NON_APPROVED,
        DIESEL_GENSET
    }

    public enum Sector {
        GENERAL,
        DAIRY,
        PHARMA,
        POWER_GENERATION,
        EMERGENCY_SERVICE
    }

    private final FuelType fuelType;
    private final Sector sector;

    public Industry(String entityId, String regionId, FuelType fuelType, Sector sector) {
        super(entityId, regionId);
        this.fuelType = fuelType;
        this.sector = sector;
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    public Sector getSector() {
        return sector;
    }

    @Override
    public long basePenaltyAmount() {
        return 100_000L;
    }
}