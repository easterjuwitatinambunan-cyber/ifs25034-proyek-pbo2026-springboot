package org.delcom.ifs25034springboot.domain.entity;

/** Satu faktor penyusun skor. points positif = red flag, negatif = mitigasi. */
public record RiskFactor(String code, String label, int points, String explanation) {
}
