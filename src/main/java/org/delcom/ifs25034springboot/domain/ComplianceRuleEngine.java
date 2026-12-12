package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.ComplianceResult;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Mesin aturan kepatuhan: menentukan jalur SDD/CDD/EDD dan dokumen tambahan.
 * Keputusan jalur berasal dari aturan eksplisit (bukan tebakan AI) sehingga konsisten dan bisa dites.
 * Daftar aturan dan dokumen di sini adalah SIMULASI untuk pembelajaran, bukan kutipan pasal regulasi.
 */
public class ComplianceRuleEngine {

    public record Rule(String name, Predicate<KycSubmission> trigger, ComplianceTier tier, List<String> documents) {
    }

    public static final String DOC_KTP = "e-KTP dan swafoto";
    public static final String DOC_INCOME = "Bukti penghasilan atau bukti usaha alternatif";
    public static final String DOC_EDD_FORM = "Formulir EDD: sumber dana dan tujuan hubungan usaha";

    private static final List<String> PEP_KEYWORDS = List.of("kepala dinas", "bupati", "wali kota", "walikota", "gubernur",
            "anggota dprd", "anggota dpr", "camat", "sekretaris daerah", "penyelenggara negara", "pejabat");
    private static final List<String> HIGH_RISK_SECTORS = List.of("valuta", "penukaran uang", "kripto", "pertambangan",
            "properti", "barang berharga");

    private final List<Rule> rules;

    public ComplianceRuleEngine(List<Rule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static ComplianceRuleEngine defaultEngine() {
        return new ComplianceRuleEngine(List.of(
                new Rule("Nasabah PEP atau terkait PEP", ComplianceRuleEngine::isPep, ComplianceTier.EDD, List.of(
                        "Surat pernyataan sumber dana dan sumber kekayaan",
                        "Dokumen jabatan atau penyelenggara negara (mis. LHKPN bila wajib lapor)",
                        "Persetujuan pejabat senior")),
                new Rule("Sektor usaha berisiko tinggi", ComplianceRuleEngine::isHighRiskSector, ComplianceTier.EDD, List.of(
                        "Izin usaha sektor khusus",
                        "Laporan keuangan atau bukti omzet 6 bulan terakhir")),
                new Rule("Skor risiko tinggi", s -> s.getRiskLevel() == RiskLevel.HIGH, ComplianceTier.EDD, List.of(
                        "Konfirmasi tertulis sumber dana",
                        "Persetujuan pejabat senior")),
                new Rule("Nasabah korporasi", s -> s.getSegment() == Segment.KORPORASI, ComplianceTier.CDD, List.of(
                        "Akta pendirian dan perubahan terakhir",
                        "Identitas pemilik manfaat (beneficial owner)",
                        "NPWP badan usaha"))));
    }

    public static boolean isPep(KycSubmission s) {
        String occupation = s.getOccupation() == null ? "" : s.getOccupation().toLowerCase(Locale.ROOT);
        return s.isPepRelated() || PEP_KEYWORDS.stream().anyMatch(occupation::contains);
    }

    public static boolean isHighRiskSector(KycSubmission s) {
        String sector = s.getSector() == null ? "" : s.getSector().toLowerCase(Locale.ROOT);
        return HIGH_RISK_SECTORS.stream().anyMatch(sector::contains);
    }

    /** Prasyarat: riskLevel pada pengajuan sudah diisi dari RiskScorer. */
    public ComplianceResult classify(KycSubmission s) {
        ComplianceTier tier = (s.getRiskLevel() == RiskLevel.LOW && s.getSegment() != Segment.KORPORASI)
                ? ComplianceTier.SDD : ComplianceTier.CDD;
        List<String> reasons = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        for (Rule rule : rules) {
            if (rule.trigger().test(s)) {
                reasons.add(rule.name());
                extra.addAll(rule.documents());
                if (rule.tier().compareTo(tier) > 0) {
                    tier = rule.tier();
                }
            }
        }
        Set<String> documents = new LinkedHashSet<>(baseDocuments(tier));
        documents.addAll(extra);
        return new ComplianceResult(tier, new ArrayList<>(documents), reasons);
    }

    static List<String> baseDocuments(ComplianceTier tier) {
        List<String> docs = new ArrayList<>(List.of(DOC_KTP));
        if (tier != ComplianceTier.SDD) {
            docs.add(DOC_INCOME);
        }
        if (tier == ComplianceTier.EDD) {
            docs.add(DOC_EDD_FORM);
        }
        return docs;
    }
}
