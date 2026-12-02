package com.cs019.grap.model;

/**
 * Result of a compliance query with the deciding rule ID and explanation.
 */
public record ComplianceDecision(ComplianceVerdict verdict, String ruleId, String reason) {
    @Override
    public String toString() {
        return verdict + " [" + ruleId + "] " + reason;
    }
}