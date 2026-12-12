package org.delcom.ifs25034springboot.domain.entity;


public enum KycStatus {
    PENDING("Menunggu Review"),
    VERIFIED("Terverifikasi"),
    REJECTED("Ditolak");

    private final String label;

    KycStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
