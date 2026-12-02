package com.cs019.grap.model;

/**
 * Vehicle fleet entity (BR-07, BR-10).
 */
public class Fleet extends Entity {
    public enum VehicleClass {
        LIGHT,
        MEDIUM_GOODS,
        HEAVY_GOODS
    }

    public enum FuelType {
        PETROL,
        DIESEL,
        CNG,
        ELECTRIC
    }

    public enum EmissionNorm {
        BS_III,
        BS_IV,
        BS_VI,
        ZERO_EMISSION
    }

    private final VehicleClass vehicleClass;
    private final FuelType fuelType;
    private final EmissionNorm emissionNorm;
    private final boolean essentialGoods;

    public Fleet(String entityId, String regionId, VehicleClass vehicleClass,
                 FuelType fuelType, EmissionNorm emissionNorm, boolean essentialGoods) {
        super(entityId, regionId);
        this.vehicleClass = vehicleClass;
        this.fuelType = fuelType;
        this.emissionNorm = emissionNorm;
        this.essentialGoods = essentialGoods;
    }

    public VehicleClass getVehicleClass() {
        return vehicleClass;
    }

    public FuelType getFuelType() {
        return fuelType;
    }

    public EmissionNorm getEmissionNorm() {
        return emissionNorm;
    }

    public boolean isEssentialGoods() {
        return essentialGoods;
    }

    @Override
    public long basePenaltyAmount() {
        return 20_000L;
    }
}