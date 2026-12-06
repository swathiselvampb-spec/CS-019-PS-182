package com.cs019.grap.cli;

import com.cs019.grap.cli.ComplianceGateway.ComplianceOutcome;
import com.cs019.grap.cli.StageGateway.StageSnapshot;
import com.cs019.grap.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Command-file processor and deterministic report dispatcher (DL-05).
 */
public class CommandProcessor {
    private static final LocalTime DEFAULT_CHECK_TIME = LocalTime.of(9, 0);

    private final Map<String, Region> regions = new TreeMap<>();
    private final Map<String, Entity> entities = new TreeMap<>();
    private final Map<String, List<ExemptionCertificate>> exemptionsByEntity = new HashMap<>();
    private final Map<String, Integer> lastObservedAqiByRegion = new HashMap<>();

    private final StageGateway stageGateway;
    private final ComplianceGateway complianceGateway;

    public CommandProcessor() {
        this(StageGateway.noOp(), ComplianceGateway.noOp());
    }

    public CommandProcessor(StageGateway stageGateway, ComplianceGateway complianceGateway) {
        this.stageGateway = Objects.requireNonNull(stageGateway, "stageGateway must not be null");
        this.complianceGateway = Objects.requireNonNull(complianceGateway, "complianceGateway must not be null");
    }

    public List<String> processLines(List<String> lines) {
        List<String> outputs = new ArrayList<>();
        int lineNum = 0;

        for (String raw : lines) {
            lineNum++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] tokens = line.split("\\s+");
            String cmd = tokens[0].toUpperCase(Locale.ROOT);

            switch (cmd) {
                case "ADD_REGION" -> handleAddRegion(tokens, lineNum);
                case "ADD_CONSTRUCTION" -> handleAddConstruction(tokens, lineNum);
                case "ADD_FLEET" -> handleAddFleet(tokens, lineNum);
                case "ADD_INDUSTRY" -> handleAddIndustry(tokens, lineNum);
                case "ADD_EXEMPTION" -> handleAddExemption(tokens, lineNum);
                case "BULLETIN" -> outputs.add(handleBulletin(tokens, lineNum));
                case "MISSING_BULLETIN" -> outputs.add(handleMissingBulletin(tokens, lineNum));
                case "CHECK" -> outputs.add(handleCheck(tokens, lineNum));
                case "INSPECT" -> outputs.add(handleInspect(tokens, lineNum));
                case "LEDGER" -> outputs.addAll(handleLedger(tokens, lineNum));
                default -> throw new IllegalArgumentException(
                        "Unknown command '" + cmd + "' at line " + lineNum);
            }
        }
        return outputs;
    }

    public Map<String, Region> getRegions() {
        return Collections.unmodifiableMap(regions);
    }

    public Map<String, Entity> getEntities() {
        return Collections.unmodifiableMap(entities);
    }

    public List<ExemptionCertificate> getExemptionsFor(String entityId) {
        return Collections.unmodifiableList(exemptionsByEntity.getOrDefault(entityId, List.of()));
    }

    private void handleAddRegion(String[] t, int lineNum) {
        requireExactArgs(t, 3, lineNum);
        String regionId = t[1];
        if (regions.containsKey(regionId)) {
            throw new IllegalArgumentException("Duplicate region '" + regionId + "' at line " + lineNum);
        }
        regions.put(regionId, new Region(regionId, t[2]));
    }

    private void handleAddConstruction(String[] t, int lineNum) {
        requireExactArgs(t, 7, lineNum);
        String entityId = t[1];
        String regionId = t[2];
        requireNewEntity(entityId, lineNum);
        requireRegion(regionId, lineNum);
        entities.put(entityId, new ConstructionSite(
                entityId,
                regionId,
                parseDouble(t[3], "areaSqM", lineNum),
                parseEnum(ConstructionSite.ProjectType.class, t[4], "projectType", lineNum),
                parseBooleanStrict(t[5], "dustPortalRegistered", lineNum),
                parseInt(t[6], "dustPortalScore", lineNum)));
    }

    private void handleAddFleet(String[] t, int lineNum) {
        requireExactArgs(t, 7, lineNum);
        String entityId = t[1];
        String regionId = t[2];
        requireNewEntity(entityId, lineNum);
        requireRegion(regionId, lineNum);
        entities.put(entityId, new Fleet(
                entityId,
                regionId,
                parseEnum(Fleet.VehicleClass.class, t[3], "vehicleClass", lineNum),
                parseEnum(Fleet.FuelType.class, t[4], "fuelType", lineNum),
                parseEnum(Fleet.EmissionNorm.class, t[5], "emissionNorm", lineNum),
                parseBooleanStrict(t[6], "essentialGoods", lineNum)));
    }

    private void handleAddIndustry(String[] t, int lineNum) {
        requireExactArgs(t, 5, lineNum);
        String entityId = t[1];
        String regionId = t[2];
        requireNewEntity(entityId, lineNum);
        requireRegion(regionId, lineNum);
        entities.put(entityId, new Industry(
                entityId,
                regionId,
                parseEnum(Industry.FuelType.class, t[3], "fuelType", lineNum),
                parseEnum(Industry.Sector.class, t[4], "sector", lineNum)));
    }

    private void handleAddExemption(String[] t, int lineNum) {
        requireExactArgs(t, 8, lineNum);
        String entityId = t[2];
        requireEntity(entityId, lineNum);

        Set<GrapStage> stages = EnumSet.noneOf(GrapStage.class);
        if (!t[4].equalsIgnoreCase("NONE")) {
            for (String s : t[4].split(",")) {
                stages.add(parseEnum(GrapStage.class, s, "stage", lineNum));
            }
        }
        LocalDate validFrom = parseDate(t[5], "validFrom", lineNum);
        LocalDate validTo = parseDate(t[6], "validTo", lineNum);
        if (validTo.isBefore(validFrom)) {
            throw new IllegalArgumentException(
                    "Exemption validTo " + validTo + " is before validFrom " + validFrom + " at line " + lineNum);
        }

        ExemptionCertificate cert = new ExemptionCertificate(
                t[1], entityId, t[3], stages, validFrom, validTo,
                parseBooleanStrict(t[7], "isNationalSecurity", lineNum));
        exemptionsByEntity.computeIfAbsent(entityId, k -> new ArrayList<>()).add(cert);
    }

    private String handleBulletin(String[] t, int lineNum) {
        requireMinArgs(t, 4, lineNum);
        String regionId = t[1];
        requireRegion(regionId, lineNum);
        LocalDate date = parseDate(t[2], "date", lineNum);

        DailyBulletin bulletin;
        if (t[3].equalsIgnoreCase("MISSING")) {
            requireExactArgs(t, 4, lineNum);
            int carriedForward = lastObservedAqiByRegion.getOrDefault(regionId, 0);
            bulletin = DailyBulletin.missingBulletin(regionId, date, carriedForward);
        } else {
            requireExactArgs(t, 7, lineNum);
            int observedAqi = parseInt(t[3], "observedAqi", lineNum);
            int f1 = parseInt(t[4], "forecastDay1", lineNum);
            int f2 = parseInt(t[5], "forecastDay2", lineNum);
            int f3 = parseInt(t[6], "forecastDay3", lineNum);
            bulletin = new DailyBulletin(regionId, date, observedAqi, f1, f2, f3, false);
            lastObservedAqiByRegion.put(regionId, observedAqi);
        }

        StageSnapshot snapshot = stageGateway.processBulletin(bulletin);
        return ReportFormatter.formatStageLog(snapshot);
    }

    private String handleMissingBulletin(String[] t, int lineNum) {
        requireExactArgs(t, 3, lineNum);
        String regionId = t[1];
        requireRegion(regionId, lineNum);
        LocalDate date = parseDate(t[2], "date", lineNum);
        int carriedForward = lastObservedAqiByRegion.getOrDefault(regionId, 0);
        DailyBulletin bulletin = DailyBulletin.missingBulletin(regionId, date, carriedForward);
        StageSnapshot snapshot = stageGateway.processBulletin(bulletin);
        return ReportFormatter.formatStageLog(snapshot);
    }

    private String handleCheck(String[] t, int lineNum) {
        requireExactArgs(t, 4, lineNum);
        String entityId = t[1];
        Entity entity = requireEntity(entityId, lineNum);
        LocalDateTime timestamp = parseTimestamp(t[2], lineNum);
        String activity = t[3].trim().toUpperCase(Locale.ROOT);

        StageSnapshot regionState = stageGateway.currentState(entity.getRegionId(), timestamp);
        List<ExemptionCertificate> exemptions = exemptionsByEntity.getOrDefault(entityId, List.of());
        ComplianceOutcome outcome = complianceGateway.evaluateAndRecord(
                entity, regionState.activeStage(), regionState.episodeId(), timestamp, activity, exemptions);
        return ReportFormatter.formatCheckResult(entityId, timestamp, activity, outcome);
    }

    private String handleInspect(String[] t, int lineNum) {
        requireExactArgs(t, 4, lineNum);
        String entityId = t[1];
        Entity entity = requireEntity(entityId, lineNum);
        LocalDate date = parseDate(t[2], "date", lineNum);
        boolean passed = parseBooleanStrict(t[3], "passed", lineNum);

        StageSnapshot regionState = stageGateway.currentState(entity.getRegionId(), date.atTime(DEFAULT_CHECK_TIME));
        EntityStatus resultingStatus = complianceGateway.inspectForReinstatement(
                entity, regionState.activeStage(), date, passed);
        return ReportFormatter.formatInspectionResult(entityId, date, passed, resultingStatus);
    }

    private List<String> handleLedger(String[] t, int lineNum) {
        requireExactArgs(t, 2, lineNum);
        String entityId = t[1];
        requireEntity(entityId, lineNum);
        List<ViolationRecord> records = complianceGateway.getLedger(entityId);
        return ReportFormatter.formatLedger(entityId, records);
    }

    private static LocalDateTime parseTimestamp(String raw, int lineNum) {
        try {
            if (raw.contains("T")) {
                return LocalDateTime.parse(raw);
            }
            return LocalDate.parse(raw).atTime(DEFAULT_CHECK_TIME);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                    "Invalid timestamp '" + raw + "' at line " + lineNum, e);
        }
    }

    private static LocalDate parseDate(String raw, String field, int lineNum) {
        try {
            return LocalDate.parse(raw);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                    "Invalid " + field + " date '" + raw + "' at line " + lineNum, e);
        }
    }

    private static int parseInt(String raw, String field, int lineNum) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid integer for " + field + " '" + raw + "' at line " + lineNum, e);
        }
    }

    private static double parseDouble(String raw, String field, int lineNum) {
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid number for " + field + " '" + raw + "' at line " + lineNum, e);
        }
    }

    private static boolean parseBooleanStrict(String raw, String field, int lineNum) {
        if ("true".equalsIgnoreCase(raw)) {
            return true;
        }
        if ("false".equalsIgnoreCase(raw)) {
            return false;
        }
        throw new IllegalArgumentException(
                "Invalid boolean for " + field + " '" + raw + "' (expected true/false) at line " + lineNum);
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> enumType, String raw, String field, int lineNum) {
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Invalid " + field + " '" + raw + "' at line " + lineNum, e);
        }
    }

    private void requireRegion(String regionId, int lineNum) {
        if (!regions.containsKey(regionId)) {
            throw new IllegalArgumentException("Unknown region '" + regionId + "' at line " + lineNum);
        }
    }

    private void requireNewEntity(String entityId, int lineNum) {
        if (entities.containsKey(entityId)) {
            throw new IllegalArgumentException("Duplicate entity '" + entityId + "' at line " + lineNum);
        }
    }

    private Entity requireEntity(String entityId, int lineNum) {
        Entity entity = entities.get(entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Unknown entity '" + entityId + "' at line " + lineNum);
        }
        return entity;
    }

    private void requireMinArgs(String[] tokens, int minExpected, int lineNum) {
        if (tokens.length < minExpected) {
            throw new IllegalArgumentException(
                    "Expected at least " + minExpected + " tokens at line " + lineNum + ", got " + tokens.length);
        }
    }

    private void requireExactArgs(String[] tokens, int expected, int lineNum) {
        if (tokens.length != expected) {
            throw new IllegalArgumentException(
                    "Expected " + expected + " tokens at line " + lineNum + ", got " + tokens.length);
        }
    }
}
