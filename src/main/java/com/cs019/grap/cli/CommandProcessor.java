package com.cs019.grap.cli;

import com.cs019.grap.model.*;
import java.time.LocalDate;
import java.util.*;

public class CommandProcessor {
    private final Map<String, Region> regions = new TreeMap<>();
    private final Map<String, Entity> entities = new TreeMap<>();
    private final Map<String, List<ExemptionCertificate>> exemptionsByEntity = new HashMap<>();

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
            String cmd = tokens[0].toUpperCase();

            switch (cmd) {
                case "ADD_REGION" -> handleAddRegion(tokens, lineNum);
                case "ADD_CONSTRUCTION" -> handleAddConstruction(tokens, lineNum);
                case "ADD_FLEET" -> handleAddFleet(tokens, lineNum);
                case "ADD_INDUSTRY" -> handleAddIndustry(tokens, lineNum);
                case "ADD_EXEMPTION" -> handleAddExemption(tokens, lineNum);
                case "BULLETIN" -> {
                    // TODO: Delegate to Akshat's StageEngine and append daily stage log
                    outputs.add("STAGE_LOG " + tokens[1] + " " + tokens[2]);
                }
                case "CHECK" -> {
                    // TODO: Delegate to Daksha's ComplianceEvaluator & PenaltyEngine
                    outputs.add("CHECK " + tokens[1] + " " + tokens[2]);
                }
                case "LEDGER" -> {
                    // TODO: Format deterministic per-entity violation ledger sorted by date/violationNumber
                    outputs.add("LEDGER " + tokens[1]);
                }
                default -> throw new IllegalArgumentException(
                        "Unknown command '" + cmd + "' at line " + lineNum);
            }
        }
        return outputs;
    }

    private void handleAddRegion(String[] t, int lineNum) {
        requireArgs(t, 3, lineNum);
        regions.put(t[1], new Region(t[1], t[2]));
    }

    private void handleAddConstruction(String[] t, int lineNum) {
        requireArgs(t, 7, lineNum);
        entities.put(t[1], new ConstructionSite(
                t[1], t[2], Double.parseDouble(t[3]),
                ConstructionSite.ProjectType.valueOf(t[4].trim().toUpperCase()),
                Boolean.parseBoolean(t[5]), Integer.parseInt(t[6])));
    }

    private void handleAddFleet(String[] t, int lineNum) {
        requireArgs(t, 7, lineNum);
        entities.put(t[1], new Fleet(
                t[1], t[2],
                Fleet.VehicleClass.valueOf(t[3].trim().toUpperCase()),
                Fleet.FuelType.valueOf(t[4].trim().toUpperCase()),
                Fleet.EmissionNorm.valueOf(t[5].trim().toUpperCase()),
                Boolean.parseBoolean(t[6])));
    }

    private void handleAddIndustry(String[] t, int lineNum) {
        requireArgs(t, 5, lineNum);
        entities.put(t[1], new Industry(
                t[1], t[2],
                Industry.FuelType.valueOf(t[3].trim().toUpperCase()),
                Industry.Sector.valueOf(t[4].trim().toUpperCase())));
    }

    private void handleAddExemption(String[] t, int lineNum) {
        requireArgs(t, 8, lineNum);
        Set<GrapStage> stages = EnumSet.noneOf(GrapStage.class);
        if (!t[4].equalsIgnoreCase("NONE")) {
            for (String s : t[4].split(",")) {
                stages.add(GrapStage.valueOf(s.trim().toUpperCase()));
            }
        }
        ExemptionCertificate cert = new ExemptionCertificate(
                t[1], t[2], t[3], stages,
                LocalDate.parse(t[5]), LocalDate.parse(t[6]), Boolean.parseBoolean(t[7]));
        exemptionsByEntity.computeIfAbsent(t[2], k -> new ArrayList<>()).add(cert);
    }

    private void requireArgs(String[] tokens, int expected, int lineNum) {
        if (tokens.length < expected) {
            throw new IllegalArgumentException(
                    "Expected at least " + expected + " tokens at line " + lineNum + ", got " + tokens.length);
        }
    }
}
