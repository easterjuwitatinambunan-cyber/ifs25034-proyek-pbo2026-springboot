package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import java.util.ArrayList;
import java.util.List;

/** Perlindungan data pribadi: masking NIK dan anonimisasi sebelum data dikirim ke AI. */
public final class PiiMasker {
    private PiiMasker() {
    }

    /** 3201234567890001 -> 3201********0001. Hanya bentuk ter-mask yang disimpan. */
    public static String maskNik(String nik) {
        if (nik == null || !nik.matches("\\d{16}")) {
            throw new ValidationException("NIK harus 16 digit angka");
        }
        return nik.substring(0, 4) + "********" + nik.substring(12);
    }

    /** Mengambil digit saja (0812-3456 -> 08123456) lalu memvalidasi panjang 9-15. */
    public static String normalizePhone(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (digits.length() < 9 || digits.length() > 15) {
            throw new ValidationException("Nomor HP harus 9-15 digit");
        }
        return digits;
    }

    public static RedactedProfile redact(KycSubmission s, int index) {
        List<String> factors = new ArrayList<>();
        s.getRiskFactors().forEach(f -> factors.add(f.label() + " (" + (f.points() > 0 ? "+" : "") + f.points() + ")"));
        return new RedactedProfile(
                "Calon Nasabah #" + (index + 1),
                s.getSegment(), s.getOccupation(), s.getSector(),
                s.getDeclaredIncome(), s.getExpectedMutation(), s.getAccountPurpose(), s.getMutationPattern(),
                s.getRiskScore(), s.getRiskLevel(), s.getComplianceTier(), factors,
                ComplianceRuleEngine.isPep(s));
    }
}
