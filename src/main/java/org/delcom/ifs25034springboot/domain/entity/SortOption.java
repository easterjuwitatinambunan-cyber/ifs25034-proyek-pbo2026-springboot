package org.delcom.ifs25034springboot.domain.entity;

import java.util.Comparator;

public enum SortOption {
    NEWEST_FIRST("Terbaru", Comparator.comparing(KycSubmission::getCreatedAt).reversed()),
    OLDEST_FIRST("Terlama", Comparator.comparing(KycSubmission::getCreatedAt)),
    RISK_HIGH_FIRST("Risiko tertinggi", Comparator.comparingInt(KycSubmission::getRiskScore).reversed()),
    RISK_LOW_FIRST("Risiko terendah", Comparator.comparingInt(KycSubmission::getRiskScore)),
    NAME_AZ("Nama A-Z", Comparator.comparing((KycSubmission s) -> s.getApplicantName().toLowerCase()));

    private final String label;
    private final Comparator<KycSubmission> comparator;

    SortOption(String label, Comparator<KycSubmission> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<KycSubmission> comparator() {
        return comparator;
    }
}
