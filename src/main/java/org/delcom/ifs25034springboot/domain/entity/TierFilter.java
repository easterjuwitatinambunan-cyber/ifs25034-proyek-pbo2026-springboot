package org.delcom.ifs25034springboot.domain.entity;

import java.util.function.Predicate;

public enum TierFilter {
    ALL("Semua jalur", s -> true),
    SDD("SDD", s -> s.getComplianceTier() == ComplianceTier.SDD),
    CDD("CDD", s -> s.getComplianceTier() == ComplianceTier.CDD),
    EDD("EDD", s -> s.getComplianceTier() == ComplianceTier.EDD);

    private final String label;
    private final Predicate<KycSubmission> predicate;

    TierFilter(String label, Predicate<KycSubmission> predicate) {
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
