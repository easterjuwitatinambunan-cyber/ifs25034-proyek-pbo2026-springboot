package org.delcom.ifs25034springboot.domain.entity;

public enum RiskLevel {
    LOW("Risiko Rendah"),
    MEDIUM("Risiko Menengah"),
    HIGH("Risiko Tinggi");

    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Ambang: >= 70 tinggi, 35-69 menengah, < 35 rendah. */
    public static RiskLevel fromScore(int score) {
        if (score >= 70) {
            return HIGH;
        }
        if (score >= 35) {
            return MEDIUM;
        }
        return LOW;
    }
}
