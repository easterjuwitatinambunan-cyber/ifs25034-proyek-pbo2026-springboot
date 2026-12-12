package org.delcom.ifs25034springboot.domain.entity;

import java.util.List;

/** Profil teranonimkan (tanpa nama, NIK, HP, perangkat). Hanya objek ini yang boleh dikirim ke layanan AI. */
public record RedactedProfile(String label, Segment segment, String occupation, String sector, long declaredIncome, long expectedMutation, String purpose, MutationPattern pattern, int riskScore, RiskLevel level, ComplianceTier tier, List<String> factors, boolean pep) {
}
