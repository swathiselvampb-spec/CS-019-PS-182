package com.cs019.grap.model;

import java.time.LocalDate;
import java.util.Objects;

public class DailyBulletin {
    private final String regionId;
    private final LocalDate date;
    private final int observedAqi;
    private final int forecastDay1;
    private final int forecastDay2;
    private final int forecastDay3;
    private final boolean missing;

    public DailyBulletin(
            String regionId,
            LocalDate date,
            int observedAqi,
            int forecastDay1,
            int forecastDay2,
            int forecastDay3,
            boolean missing) {
        if (regionId == null || regionId.isBlank()) {
            throw new IllegalArgumentException("regionId must not be blank");
        }
        this.regionId = regionId.trim();
        this.date = Objects.requireNonNull(date, "date must not be null");
        if (!missing && (observedAqi < 0 || forecastDay1 < 0 || forecastDay2 < 0 || forecastDay3 < 0)) {
            throw new IllegalArgumentException("AQI values cannot be negative");
        }
        this.observedAqi = observedAqi;
        this.forecastDay1 = forecastDay1;
        this.forecastDay2 = forecastDay2;
        this.forecastDay3 = forecastDay3;
        this.missing = missing;
    }

    public static DailyBulletin missingBulletin(String regionId, LocalDate date, int carriedForwardAqi) {
        return new DailyBulletin(
                regionId, date, carriedForwardAqi, carriedForwardAqi, carriedForwardAqi, carriedForwardAqi, true);
    }

    public String getRegionId() { return regionId; }
    public LocalDate getDate() { return date; }
    public int getObservedAqi() { return observedAqi; }
    public int getForecastDay1() { return forecastDay1; }
    public int getForecastDay2() { return forecastDay2; }
    public int getForecastDay3() { return forecastDay3; }
    public boolean isMissing() { return missing; }
}