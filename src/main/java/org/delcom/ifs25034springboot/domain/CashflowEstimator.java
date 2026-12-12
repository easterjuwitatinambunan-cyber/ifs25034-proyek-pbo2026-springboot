package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;

/**
 * Estimasi arus kas bersih bulanan untuk nasabah tanpa slip gaji.
 * Hanya satu angka turunan pada pengajuan, bukan buku kas atau saldo.
 */
public final class CashflowEstimator {
    private CashflowEstimator() {
    }

    public static long netMonthly(long dailyRevenue, int workDays, long monthlyCost) {
        return Math.max(dailyRevenue * workDays - monthlyCost, 0);
    }

    /** Penghasilan yang dipakai untuk menilai: arus kas bersih jika ada catatan harian, kalau tidak penghasilan yang dinyatakan. */
    public static long effectiveIncome(KycSubmission s) {
        if (s.getDailyRevenue() > 0 && s.getWorkDaysPerMonth() > 0) {
            return netMonthly(s.getDailyRevenue(), s.getWorkDaysPerMonth(), s.getMonthlyCost());
        }
        return s.getDeclaredIncome();
    }
}
