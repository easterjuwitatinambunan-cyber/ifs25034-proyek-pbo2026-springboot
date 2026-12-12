package org.delcom.ifs25034springboot.domain.entity;


public enum Recommendation {
    APPROVE("Setujui"),
    APPROVE_MONITOR("Setujui dengan pemantauan"),
    REVIEW_EDD("Tinjau EDD sebelum memutuskan");

    private final String label;

    Recommendation(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
