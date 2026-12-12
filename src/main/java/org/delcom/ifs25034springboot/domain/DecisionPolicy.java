package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.Recommendation;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;

/** Rekomendasi sistem dan deteksi override: keputusan petugas yang berlawanan dengan sistem wajib beralasan. */
public final class DecisionPolicy {
    private DecisionPolicy() {
    }

    public static Recommendation recommend(RiskLevel level, ComplianceTier tier) {
        if (level == RiskLevel.HIGH || tier == ComplianceTier.EDD) {
            return Recommendation.REVIEW_EDD;
        }
        if (level == RiskLevel.MEDIUM) {
            return Recommendation.APPROVE_MONITOR;
        }
        return Recommendation.APPROVE;
    }

    public static boolean isOverride(RiskLevel level, ComplianceTier tier, KycStatus decision) {
        Recommendation rec = recommend(level, tier);
        boolean recommendsApproval = rec == Recommendation.APPROVE || rec == Recommendation.APPROVE_MONITOR;
        return (recommendsApproval && decision == KycStatus.REJECTED)
                || (level == RiskLevel.HIGH && decision == KycStatus.VERIFIED);
    }
}
