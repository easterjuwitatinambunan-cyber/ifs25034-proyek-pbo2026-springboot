package org.delcom.ifs25034springboot.domain.entity;

public enum LimitTier {
    MIKRO("Tier Mikro"),
    DASAR("Tier Dasar"),
    STANDAR("Tier Standar");

    private final String label;

    LimitTier(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static LimitTier of(long dailyLimit) {
        if (dailyLimit <= 1_000_000L) {
            return MIKRO;
        }
        if (dailyLimit <= 5_000_000L) {
            return DASAR;
        }
        return STANDAR;
    }
}
