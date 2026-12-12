package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.ComplianceResult;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RiskAssessment;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Merakit/mengubah pengajuan dari input (validasi, masking, hashing) dan menghitung seluruh hasil analisis turunan. */
public class KycAnalyzer {
    private final ComplianceRuleEngine engine;
    private final PiiHasher hasher;

    public KycAnalyzer(ComplianceRuleEngine engine, PiiHasher hasher) {
        this.engine = engine;
        this.hasher = hasher;
    }

    public KycSubmission create(int userId, KycInput in, LocalDateTime now) {
        KycSubmission s = new KycSubmission();
        s.setUserId(userId);
        s.setStatus(KycStatus.PENDING);
        s.setCreatedAt(now);
        fill(s, in, true);
        return s;
    }

    /** Mengubah data pengajuan. NIK dan nomor HP yang dikosongkan berarti tidak diubah (hanya bentuk ter-mask/hash yang tersimpan). */
    public void edit(KycSubmission s, KycInput in) {
        fill(s, in, false);
    }

    private void fill(KycSubmission s, KycInput in, boolean identityRequired) {
        String name = required(in.applicantName(), "Nama calon nasabah");
        if (name.length() > 100) {
            throw new ValidationException("Nama calon nasabah maksimal 100 karakter");
        }
        if (in.segment() == null) {
            throw new ValidationException("Segmen wajib dipilih");
        }
        if (in.declaredIncome() < 0) {
            throw new ValidationException("Penghasilan tidak boleh negatif");
        }
        if (in.expectedMutation() <= 0) {
            throw new ValidationException("Estimasi mutasi harus lebih dari 0");
        }
        if (in.dailyRevenue() < 0 || in.monthlyCost() < 0) {
            throw new ValidationException("Omzet harian dan biaya bulanan tidak boleh negatif");
        }
        if (in.workDaysPerMonth() < 0 || in.workDaysPerMonth() > 31) {
            throw new ValidationException("Hari kerja per bulan harus 0-31");
        }
        String occupation = required(in.occupation(), "Pekerjaan");
        String sector = required(in.sector(), "Sektor usaha");
        String purpose = required(in.accountPurpose(), "Tujuan pembukaan rekening");
        String nikMasked = identityRequired || present(in.nik()) ? PiiMasker.maskNik(in.nik()) : s.getNikMasked();
        String phoneHash = identityRequired || present(in.phone())
                ? hasher.hash(PiiMasker.normalizePhone(in.phone())) : s.getPhoneHash();

        s.setApplicantName(name);
        s.setNikMasked(nikMasked);
        s.setPhoneHash(phoneHash);
        s.setDeviceId(in.deviceId() == null ? "" : in.deviceId().trim());
        s.setAddressVerifiable(in.addressVerifiable());
        s.setSegment(in.segment());
        s.setOccupation(occupation);
        s.setSector(sector);
        s.setDeclaredIncome(in.declaredIncome());
        s.setExpectedMutation(in.expectedMutation());
        s.setAccountPurpose(purpose);
        s.setMutationPattern(in.mutationPattern() == null ? MutationPattern.CONSISTENT : in.mutationPattern());
        s.setDailyRevenue(in.dailyRevenue());
        s.setWorkDaysPerMonth(in.workDaysPerMonth());
        s.setMonthlyCost(in.monthlyCost());
        s.setAltEvidenceComplete(in.altEvidenceComplete());
        s.setDocSuspicious(in.docSuspicious());
        s.setPepRelated(in.pepRelated());
        if (identityRequired || in.docPath() != null) {
            s.setDocPath(in.docPath());
        }
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static String required(String value, String field) {
        if (!present(value)) {
            throw new ValidationException(field + " wajib diisi");
        }
        return value.trim();
    }

    /** Menghitung skor, jalur, dokumen wajib, limit, dan arus kas. Kluster harus sudah ditetapkan lebih dulu. */
    public void analyze(KycSubmission s) {
        s.setNetCashflow(CashflowEstimator.netMonthly(s.getDailyRevenue(), s.getWorkDaysPerMonth(), s.getMonthlyCost()));
        RiskAssessment assessment = RiskScorer.assess(s);
        s.setRiskScore(assessment.score());
        s.setRiskLevel(assessment.level());
        s.setRiskFactors(new ArrayList<>(assessment.factors()));
        ComplianceResult compliance = engine.classify(s);
        s.setComplianceTier(compliance.tier());
        s.setExtraDocuments(new ArrayList<>(compliance.extraDocuments()));
        s.setRecommendedLimit(LimitPolicy.recommend(s.getRiskLevel(), s.getSegment(),
                CashflowEstimator.effectiveIncome(s), s.getComplianceTier()));
    }

    public void analyzeAll(List<KycSubmission> all) {
        ClusterDetector.assign(all);
        all.forEach(this::analyze);
    }
}
