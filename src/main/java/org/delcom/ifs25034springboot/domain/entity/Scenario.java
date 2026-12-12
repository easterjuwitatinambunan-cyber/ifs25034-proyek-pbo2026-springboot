package org.delcom.ifs25034springboot.domain.entity;

/** Skenario simulasi untuk generator data AI. */
public enum Scenario {
    MIXED("Campuran realistis", "Campuran nasabah normal, pekerja informal, dan beberapa anomali ringan."),
    INFORMAL("Pekerja informal & UMKM", "Ojol, freelancer, dan pedagang UMKM QRIS tanpa slip gaji, dengan catatan pendapatan harian."),
    MULE_NETWORK("Jaringan rekening penampung", "Beberapa pengajuan berbagi nomor HP atau perangkat, mutasi jauh di atas penghasilan, alamat sulit diverifikasi."),
    PEP_CORPORATE("PEP & korporasi sektor khusus", "Pejabat daerah dan korporasi di sektor berisiko (pertambangan, properti) yang memicu EDD.");

    private final String label;
    private final String description;

    Scenario(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String label() {
        return label;
    }

    public String description() {
        return description;
    }
}
