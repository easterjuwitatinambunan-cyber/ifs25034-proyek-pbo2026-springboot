package org.delcom.ifs25034springboot.adapter.presenter;

import org.delcom.ifs25034springboot.domain.Rupiah;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.LimitTier;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;

/** Format tampilan: uang Rp 1,000,000.00, label kluster, dan parsing angka dari form. */
public final class KycPresenter {
    private KycPresenter() {
    }

    public static String money(long amount) {
        return Rupiah.format(amount);
    }

    public static String limit(long dailyLimit) {
        return Rupiah.format(dailyLimit) + " / hari (" + LimitTier.of(dailyLimit).label() + ")";
    }

    public static String score(KycSubmission s) {
        return s.getRiskScore() + " / 100";
    }

    public static String clusterLabel(KycSubmission s) {
        if (s.getClusterSize() <= 1) {
            return "Tidak ada kluster";
        }
        String id = s.getClusterId() != null && s.getClusterId() > 0 ? "#" + s.getClusterId() : "baru";
        return "Kluster " + id + " (" + s.getClusterSize() + " pengajuan)";
    }

    public static String factorLine(RiskFactor f) {
        return (f.points() > 0 ? "+" : "") + f.points() + "  " + f.label();
    }

    public static String riskCssClass(RiskLevel level) {
        if (level == RiskLevel.HIGH) {
            return "badge-high";
        }
        if (level == RiskLevel.MEDIUM) {
            return "badge-medium";
        }
        return "badge-low";
    }

    /** Menerima "5.000.000", "5000000", atau "Rp 5,000,000"; menolak teks tanpa angka. */
    public static long parseMoney(String field, String text) {
        String digits = text == null ? "" : text.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            throw new ValidationException(field + " harus berupa angka");
        }
        if (digits.length() > 15) {
            throw new ValidationException(field + " terlalu besar");
        }
        return Long.parseLong(digits);
    }

    /** Seperti parseMoney, tetapi kosong dianggap 0 (untuk isian opsional). */
    public static long parseMoneyOrZero(String field, String text) {
        return text == null || text.isBlank() ? 0 : parseMoney(field, text);
    }
}
