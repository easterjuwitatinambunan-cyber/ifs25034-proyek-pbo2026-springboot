package org.delcom.ifs25034springboot.domain.entity;

/** Ringkasan kartu dashboard (pengganti saldo pada pola modul). */
public record KycSummary(int total, int pending, int verified, int rejected, int highRisk, int clustered) {
}
