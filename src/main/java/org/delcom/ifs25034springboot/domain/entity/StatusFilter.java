package org.delcom.ifs25034springboot.domain.entity;

import java.util.function.Predicate;

public enum StatusFilter {
    ALL("Semua status", s -> true),
    PENDING("Menunggu Review", s -> s.getStatus() == KycStatus.PENDING),
    VERIFIED("Terverifikasi", s -> s.getStatus() == KycStatus.VERIFIED),
    REJECTED("Ditolak", s -> s.getStatus() == KycStatus.REJECTED);

    private final String label;
    private final Predicate<KycSubmission> predicate;

    StatusFilter(String label, Predicate<KycSubmission> predicate) {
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
