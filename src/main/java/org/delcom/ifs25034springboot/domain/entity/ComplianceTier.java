package org.delcom.ifs25034springboot.domain.entity;

/** Jalur uji tuntas. Urutan ordinal dipakai untuk naik tingkat: SDD < CDD < EDD. */
public enum ComplianceTier {
    SDD("SDD (CDD Sederhana)"),
    CDD("CDD (Standar)"),
    EDD("EDD (Uji Tuntas Lanjut)");

    private final String label;

    ComplianceTier(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
