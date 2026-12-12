package org.delcom.ifs25034springboot.domain.entity;


public enum MutationPattern {
    CONSISTENT("Konsisten dengan tujuan rekening"),
    PURPOSE_MISMATCH("Tidak konsisten dengan tujuan rekening"),
    RAPID_SMALL_DEPOSITS("Setoran kecil berulang lalu cepat keluar");

    private final String label;

    MutationPattern(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
