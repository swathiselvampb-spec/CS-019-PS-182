package com.cs019.grap.model;

import java.util.Objects;

public class Region {
    private final String regionId;
    private final String name;

    public Region(String regionId, String name) {
        if (regionId == null || regionId.isBlank()) {
            throw new IllegalArgumentException("regionId must not be blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.regionId = regionId.trim();
        this.name = name.trim();
    }

    public String getRegionId() {
        return regionId;
    }

    public String getName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Region region)) return false;
        return regionId.equals(region.regionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(regionId);
    }
}