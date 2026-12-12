package org.delcom.ifs25034springboot.domain.entity;

/** Data mentah pengajuan dari form atau generator AI (masih berisi NIK dan nomor HP utuh). */
public record KycInput(String applicantName, String nik, String phone, String deviceId, boolean addressVerifiable, Segment segment, String occupation, String sector, long declaredIncome, long expectedMutation, String accountPurpose, MutationPattern mutationPattern, long dailyRevenue, int workDaysPerMonth, long monthlyCost, boolean altEvidenceComplete, boolean docSuspicious, boolean pepRelated, String docPath) {
}
