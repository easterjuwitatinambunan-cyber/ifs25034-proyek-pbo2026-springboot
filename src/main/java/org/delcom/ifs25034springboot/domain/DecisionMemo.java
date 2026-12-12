package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.LimitTier;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Draf Berita Acara Keputusan KYC dari template deterministik. NIK selalu dalam bentuk ter-mask. */
public final class DecisionMemo {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DecisionMemo() {
    }

    public static String generate(KycSubmission s, KycStatus decision, List<String> considered, String reason,
                                  String overrideReason, boolean seniorApproved, String officerName, LocalDateTime when) {
        StringBuilder sb = new StringBuilder();
        sb.append("BERITA ACARA KEPUTUSAN KYC\n");
        sb.append("Nomor berkas      : KYC-").append(s.getId() == null ? "-" : s.getId().toString()).append('\n');
        sb.append("Tanggal           : ").append(FORMAT.format(when)).append('\n');
        sb.append("Petugas           : ").append(officerName).append('\n');
        sb.append("Calon nasabah     : ").append(s.getApplicantName()).append(" (NIK ").append(s.getNikMasked()).append(")\n");
        sb.append("Segmen            : ").append(s.getSegment().label()).append('\n');
        sb.append("Skor risiko       : ").append(s.getRiskScore()).append("/100 (").append(s.getRiskLevel().label()).append(")\n");
        sb.append("Jalur kepatuhan   : ").append(s.getComplianceTier().label()).append('\n');
        sb.append("Kluster           : ").append(s.getClusterSize() > 1
                ? s.getClusterSize() + " pengajuan terhubung" : "Tidak ada").append('\n');
        sb.append("Rekomendasi sistem: ").append(DecisionPolicy.recommend(s.getRiskLevel(), s.getComplianceTier()).label()).append('\n');
        sb.append("Limit harian      : ").append(Rupiah.format(s.getRecommendedLimit()))
                .append(" (").append(LimitTier.of(s.getRecommendedLimit()).label()).append(")\n");
        sb.append("\nFaktor risiko:\n");
        for (RiskFactor f : s.getRiskFactors()) {
            sb.append("- [").append(f.points() > 0 ? "+" : "").append(f.points()).append("] ")
                    .append(f.label()).append(": ").append(f.explanation()).append('\n');
        }
        sb.append("\nDokumen wajib:\n");
        s.getExtraDocuments().forEach(d -> sb.append("- ").append(d).append('\n'));
        sb.append("\nKEPUTUSAN: ").append(decision == KycStatus.VERIFIED ? "DISETUJUI" : "DITOLAK").append('\n');
        sb.append("Pertimbangan utama petugas:\n");
        considered.forEach(c -> sb.append("- ").append(c).append('\n'));
        sb.append("Alasan petugas: ").append(reason).append('\n');
        if (overrideReason != null && !overrideReason.isBlank()) {
            sb.append("Alasan override terhadap rekomendasi sistem: ").append(overrideReason).append('\n');
        }
        if (s.getComplianceTier() == ComplianceTier.EDD) {
            sb.append("Persetujuan pejabat senior: ").append(seniorApproved ? "Sudah diperoleh" : "Belum").append('\n');
        }
        sb.append("\nCatatan: skor dan jalur dihitung sistem berbasis aturan; keputusan akhir ada pada petugas. ")
                .append("Data pada aplikasi ini adalah simulasi.\n");
        return sb.toString();
    }
}
