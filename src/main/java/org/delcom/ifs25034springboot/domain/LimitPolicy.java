package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.entity.Segment;

/** Rekomendasi limit transaksi harian yang proporsional dengan penghasilan efektif dan dibatasi oleh tingkat risiko. */
public final class LimitPolicy {
    static final long FLOOR = 500_000L;
    static final long STEP = 50_000L;

    private LimitPolicy() {
    }

    public static long recommend(RiskLevel level, Segment segment, long effectiveIncome, ComplianceTier tier) {
        long cap;
        if (level == RiskLevel.HIGH) {
            cap = 1_000_000L;
        } else if (level == RiskLevel.MEDIUM) {
            cap = 5_000_000L;
        } else {
            cap = segment == Segment.KORPORASI ? 100_000_000L : 25_000_000L;
        }
        if (tier == ComplianceTier.EDD) {
            cap = Math.min(cap, 1_000_000L);
        }
        long proportional = Math.max(effectiveIncome / 20, FLOOR);
        long value = Math.min(proportional, cap);
        return value / STEP * STEP;
    }
}
