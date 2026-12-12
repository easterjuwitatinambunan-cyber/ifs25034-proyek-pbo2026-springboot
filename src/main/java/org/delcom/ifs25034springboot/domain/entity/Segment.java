package org.delcom.ifs25034springboot.domain.entity;

public enum Segment {
    GIG_ECONOMY("Gig Economy / Ojol", true),
    UMKM_QRIS("UMKM QRIS", true),
    KARYAWAN("Karyawan Reguler", false),
    KORPORASI("Korporasi / Giro", false);

    private final String label;
    private final boolean informal;

    Segment(String label, boolean informal) {
        this.label = label;
        this.informal = informal;
    }

    public String label() {
        return label;
    }

    public boolean isInformal() {
        return informal;
    }
}
