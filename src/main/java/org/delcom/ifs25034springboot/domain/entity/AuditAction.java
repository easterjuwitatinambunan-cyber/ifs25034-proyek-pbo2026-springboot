package org.delcom.ifs25034springboot.domain.entity;


public enum AuditAction {
    CREATED("Pengajuan dibuat"),
    UPDATED("Data pengajuan diperbarui"),
    DECIDED("Keputusan diambil"),
    DELETED("Pengajuan dihapus");

    private final String label;

    AuditAction(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
