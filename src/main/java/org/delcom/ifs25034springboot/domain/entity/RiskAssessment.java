package org.delcom.ifs25034springboot.domain.entity;

import java.util.List;

/** Hasil penilaian risiko. */
public record RiskAssessment(int score, RiskLevel level, List<RiskFactor> factors) {
}
