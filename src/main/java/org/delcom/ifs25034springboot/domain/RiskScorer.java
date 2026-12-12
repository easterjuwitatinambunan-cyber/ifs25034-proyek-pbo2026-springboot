package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RiskAssessment;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Skor risiko 0-100 berbasis aturan yang transparan (bisa diaudit dan dites).
 * Skor TIDAK berasal dari AI. Setiap faktor membawa poin dan penjelasan.
 */
public final class RiskScorer {
    private RiskScorer() {
    }

    public static RiskAssessment assess(KycSubmission s) {
        List<RiskFactor> factors = new ArrayList<>();

        long income = Math.max(CashflowEstimator.effectiveIncome(s), 1);
        double ratio = (double) s.getExpectedMutation() / income;
        String ratioText = String.format(Locale.US, "Estimasi mutasi %.1fx penghasilan efektif", ratio);
        if (ratio > 10) {
            factors.add(new RiskFactor("MUTATION_RATIO", "Estimasi mutasi jauh di atas penghasilan", 30, ratioText));
        } else if (ratio > 5) {
            factors.add(new RiskFactor("MUTATION_RATIO", "Estimasi mutasi jauh di atas penghasilan", 20, ratioText));
        } else if (ratio > 3) {
            factors.add(new RiskFactor("MUTATION_RATIO", "Estimasi mutasi di atas penghasilan", 10, ratioText));
        }

        int others = s.getClusterSize() - 1;
        if (others >= 2) {
            factors.add(new RiskFactor("CLUSTER", "Terhubung dengan pengajuan lain (kluster)", 20,
                    "Berbagi nomor HP atau perangkat dengan " + others + " pengajuan lain"));
        } else if (others == 1) {
            factors.add(new RiskFactor("CLUSTER", "Terhubung dengan pengajuan lain (kluster)", 10,
                    "Berbagi nomor HP atau perangkat dengan 1 pengajuan lain"));
        }

        if (s.getMutationPattern() == MutationPattern.PURPOSE_MISMATCH) {
            factors.add(new RiskFactor("PURPOSE_MISMATCH", "Pola mutasi tidak sesuai tujuan rekening", 15,
                    "Tujuan yang dinyatakan tidak sejalan dengan pola mutasi yang diharapkan"));
        } else if (s.getMutationPattern() == MutationPattern.RAPID_SMALL_DEPOSITS) {
            factors.add(new RiskFactor("RAPID_SMALL_DEPOSITS", "Setoran kecil berulang lalu cepat keluar", 10,
                    "Pola ini umum pada rekening penampung dan transaksi judi daring"));
        }

        if (!s.isAddressVerifiable()) {
            factors.add(new RiskFactor("ADDRESS_UNVERIFIED", "Alamat domisili tidak dapat diverifikasi", 15,
                    "Alamat tidak lengkap atau tidak ditemukan saat pengecekan"));
        }
        if (s.isDocSuspicious()) {
            factors.add(new RiskFactor("DOC_INDICATOR", "Indikator dokumen mencurigakan (simulasi/manual)", 10,
                    "Ditandai oleh petugas atau data simulasi, bukan hasil deteksi forensik otomatis"));
        }
        if (ComplianceRuleEngine.isPep(s)) {
            factors.add(new RiskFactor("PEP", "Nasabah PEP atau terkait PEP", 10,
                    "Memerlukan perlakuan khusus pada jalur uji tuntas"));
        }
        if (s.isAltEvidenceComplete()) {
            factors.add(new RiskFactor("ALT_EVIDENCE", "Bukti alternatif usaha/pendapatan lengkap", -10,
                    "Pembukuan, riwayat QRIS, atau akun mitra mendukung penghasilan yang dinyatakan"));
        }

        int sum = factors.stream().mapToInt(RiskFactor::points).sum();
        int score = Math.max(0, Math.min(100, sum));
        return new RiskAssessment(score, RiskLevel.fromScore(score), factors);
    }
}
