package org.delcom.ifs25034springboot.domain.entity;

import java.util.function.Predicate;

public enum RiskLevelFilter {
    ALL("Semua tingkat risiko", s -> true),
    HIGH("High Risk (>= 70)", s -> s.getRiskLevel() == RiskLevel.HIGH),
    MEDIUM("Medium Risk (35-69)", s -> s.getRiskLevel() == RiskLevel.MEDIUM),
    LOW("Low Risk (< 35)", s -> s.getRiskLevel() == RiskLevel.LOW);

    private final String label;
    private final Predicate<KycSubmission> predicate;

    RiskLevelFilter(String label, Predicate<KycSubmission> predicate) {
        this.label = label;
        this.predicate = predicate;
    }

    public String label() {
        return label;
    }

    public boolean matches(KycSubmission s) {
        return predicate.test(s);
    }
}
