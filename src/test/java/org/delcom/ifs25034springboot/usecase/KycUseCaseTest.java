package org.delcom.ifs25034springboot.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryAuditLogRepository;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryKycRepository;
import org.delcom.ifs25034springboot.domain.entity.*;
import org.delcom.ifs25034springboot.domain.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

class KycUseCaseTest {
    private final User owner = TestData.user(1, Role.USER);
    private final User other = TestData.user(2, Role.USER);
    private final User admin = TestData.user(99, Role.ADMIN);
    private InMemoryKycRepository repo;
    private InMemoryAuditLogRepository audit;
    private KycUseCase uc;

    @BeforeEach
    void setUp() {
        repo = new InMemoryKycRepository();
        audit = new InMemoryAuditLogRepository();
        uc = new KycUseCase(repo, audit, TestData.ANALYZER,
                Clock.fixed(Instant.parse("2026-12-01T02:00:00Z"), ZoneId.of("UTC")));
    }

    private KycSubmission save(User actor, TestData.In in) {
        List<KycSubmission> items = new ArrayList<>();
        items.add(TestData.ANALYZER.create(actor.getId(), in.build(), TestData.NOW));
        return uc.saveAll(actor, items).get(0);
    }

    private TestData.In pep() {
        TestData.In in = TestData.in();
        in.occupation = "Kepala Dinas PU";
        in.phone = "081200000001";
        return in;
    }

    private TestData.In high() {
        TestData.In in = TestData.in();
        in.mutation = 90_000_000;
        in.address = false;
        in.pattern = MutationPattern.PURPOSE_MISMATCH;
        in.doc = true;
        in.pep = true;
        in.phone = "081200000002";
        return in;
    }

    private static List<String> considered() {
        return List.of("Rasio mutasi");
    }

    @Test
    void saveAllValidatesAndAudits() {
        assertThrows(ValidationException.class, () -> uc.saveAll(owner, null));
        assertThrows(ValidationException.class, () -> uc.saveAll(owner, List.of()));
        KycSubmission s = save(owner, TestData.in());
        assertNotNull(s.getId());
        assertEquals(owner.getId(), s.getUserId());
        assertEquals(ComplianceTier.SDD, s.getComplianceTier());
        List<AuditLog> trail = uc.auditTrail(owner, s.getId());
        assertEquals(1, trail.size());
        assertEquals(AuditAction.CREATED, trail.get(0).getAction());
    }

    @Test
    void saveRecalculatesClusters() {
        TestData.In first = TestData.in();
        first.phone = "081200000010";
        KycSubmission a = save(owner, first);
        assertEquals(1, a.getClusterSize());
        TestData.In second = TestData.in();
        second.phone = "081200000011";
        KycSubmission b = save(other, second);
        assertEquals(2, b.getClusterSize());
        assertEquals(2, repo.findById(a.getId()).orElseThrow().getClusterSize());
        assertTrue(repo.findById(a.getId()).orElseThrow().getRiskFactors().stream().anyMatch(f -> f.code().equals("CLUSTER")));
    }

    @Test
    void listFiltersAndSorts() {
        TestData.In a = TestData.in();
        a.name = "Citra";
        a.device = "A";
        a.phone = "081200000020";
        KycSubmission sa = save(owner, a);
        TestData.In b = high();
        b.name = "Andi";
        b.device = "B";
        b.sector = "Properti";
        b.occupation = "Pemilik Usaha";
        KycSubmission sb = save(owner, b);
        save(other, cloneDevice("Z", "081200000099"));

        ListQuery q = ListQuery.defaults();
        assertEquals(2, uc.list(owner, q).size());
        assertEquals(1, uc.list(other, q).size());

        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, " citra ")).size());
        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "staf")).size());
        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "properti")).size());
        assertEquals(0, uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "tidak-ada")).size());
        assertEquals(2, uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, null)).size());
        assertEquals("Andi", uc.list(owner, new ListQuery(SortOption.NAME_AZ, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "")).get(0).getApplicantName());
        assertEquals("Andi", uc.list(owner, new ListQuery(SortOption.RISK_HIGH_FIRST, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "")).get(0).getApplicantName());
        assertEquals("Citra", uc.list(owner, new ListQuery(SortOption.RISK_LOW_FIRST, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "")).get(0).getApplicantName());
        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NEWEST_FIRST, StatusFilter.ALL, RiskLevelFilter.HIGH, TierFilter.ALL, "")).size());
        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NEWEST_FIRST, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.EDD, "")).size());
        assertEquals(2, uc.list(owner, new ListQuery(SortOption.OLDEST_FIRST, StatusFilter.PENDING, RiskLevelFilter.ALL, TierFilter.ALL, "")).size());
        uc.decide(owner, sa.getId(), KycStatus.VERIFIED, considered(), "Dokumen lengkap", false, null);
        assertEquals(1, uc.list(owner, new ListQuery(SortOption.NEWEST_FIRST, StatusFilter.VERIFIED, RiskLevelFilter.ALL, TierFilter.ALL, "")).size());
        assertNotNull(sb.getId());
    }

    private TestData.In cloneDevice(String device, String phone) {
        TestData.In in = TestData.in();
        in.device = device;
        in.phone = phone;
        in.name = "Zahra";
        return in;
    }

    @Test
    void listOfAndGetAccessRules() {
        KycSubmission s = save(owner, TestData.in());
        assertThrows(ForbiddenException.class, () -> uc.listOf(other, owner.getId(), ListQuery.defaults()));
        assertEquals(1, uc.listOf(admin, owner.getId(), ListQuery.defaults()).size());
        assertEquals(s.getId(), uc.get(owner, s.getId()).getId());
        assertEquals(s.getId(), uc.get(admin, s.getId()).getId());
        assertThrows(ForbiddenException.class, () -> uc.get(other, s.getId()));
        assertThrows(EntityNotFoundException.class, () -> uc.get(owner, 999));
    }

    @Test
    void decideApproveAndReject() {
        KycSubmission s = save(owner, TestData.in());
        KycSubmission done = uc.decide(owner, s.getId(), KycStatus.VERIFIED, considered(), "  Dokumen lengkap  ", false, null);
        assertEquals(KycStatus.VERIFIED, done.getStatus());
        assertEquals("Dokumen lengkap", done.getDecisionReason());
        assertNotNull(done.getDecidedAt());
        assertTrue(done.getDecisionMemo().contains("DISETUJUI"));
        assertFalse(done.getDecisionMemo().contains("Alasan override"));
        List<AuditLog> trail = uc.auditTrail(owner, s.getId());
        assertEquals(2, trail.size());
        assertEquals(AuditAction.DECIDED, trail.get(1).getAction());
        assertEquals("VERIFIED", trail.get(1).getToStatus());
        assertFalse(trail.get(1).getReason().contains("Override"));

        TestData.In rin = TestData.in();
        rin.phone = "081200000030";
        rin.device = "R";
        KycSubmission r = save(owner, rin);
        assertThrows(ValidationException.class, () -> uc.decide(owner, r.getId(), KycStatus.REJECTED, considered(), "Dokumen janggal", false, null));
        assertThrows(ValidationException.class, () -> uc.decide(owner, r.getId(), KycStatus.REJECTED, considered(), "Dokumen janggal", false, "  "));
        KycSubmission rejected = uc.decide(owner, r.getId(), KycStatus.REJECTED, considered(), "Dokumen janggal", false, " Ada indikasi pemalsuan ");
        assertEquals(KycStatus.REJECTED, rejected.getStatus());
        assertTrue(rejected.getDecisionMemo().contains("Ada indikasi pemalsuan"));
        assertTrue(uc.auditTrail(owner, r.getId()).get(1).getReason().contains("Override: Ada indikasi pemalsuan"));
    }

    @Test
    void decideEddRequiresSeniorApproval() {
        KycSubmission s = save(owner, pep());
        assertEquals(ComplianceTier.EDD, s.getComplianceTier());
        assertThrows(ValidationException.class, () -> uc.decide(owner, s.getId(), KycStatus.VERIFIED, considered(), "Sudah lengkap", false, null));
        KycSubmission ok = uc.decide(owner, s.getId(), KycStatus.VERIFIED, considered(), "Sudah lengkap", true, null);
        assertTrue(ok.getDecisionMemo().contains("Sudah diperoleh"));

        KycSubmission h = save(owner, high());
        assertEquals(RiskLevel.HIGH, h.getRiskLevel());
        assertThrows(ValidationException.class, () -> uc.decide(owner, h.getId(), KycStatus.VERIFIED, considered(), "Setuju saja", true, null));
        KycSubmission approved = uc.decide(owner, h.getId(), KycStatus.VERIFIED, considered(), "Setuju saja", true, "Bukti tambahan valid");
        assertEquals(KycStatus.VERIFIED, approved.getStatus());
    }

    @Test
    void decideValidationAndPermissions() {
        KycSubmission s = save(owner, TestData.in());
        int id = s.getId();
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.PENDING, considered(), "Alasan", false, null));
        assertThrows(EntityNotFoundException.class, () -> uc.decide(owner, 999, KycStatus.VERIFIED, considered(), "Alasan", false, null));
        assertThrows(ForbiddenException.class, () -> uc.decide(other, id, KycStatus.VERIFIED, considered(), "Alasan", false, null));
        assertThrows(ForbiddenException.class, () -> uc.decide(admin, id, KycStatus.VERIFIED, considered(), "Alasan", false, null));
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.VERIFIED, null, "Alasan", false, null));
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.VERIFIED, List.of(), "Alasan", false, null));
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.VERIFIED, considered(), null, false, null));
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.VERIFIED, considered(), " ab ", false, null));
        uc.decide(owner, id, KycStatus.VERIFIED, considered(), "Alasan", false, null);
        assertThrows(ValidationException.class, () -> uc.decide(owner, id, KycStatus.VERIFIED, considered(), "Alasan", false, null));
    }

    @Test
    void deleteRules() {
        KycSubmission s = save(owner, TestData.in());
        assertThrows(ForbiddenException.class, () -> uc.delete(other, s.getId()));
        assertThrows(ForbiddenException.class, () -> uc.delete(admin, s.getId()));
        assertThrows(EntityNotFoundException.class, () -> uc.delete(owner, 999));
        uc.delete(owner, s.getId());
        assertTrue(repo.findById(s.getId()).isEmpty());
        assertEquals(AuditAction.DELETED, audit.findBySubmissionId(s.getId()).get(1).getAction());
    }

    @Test
    void decidedSubmissionsAreFrozen() {
        TestData.In in = TestData.in();
        in.device = "SHARED";
        KycSubmission a = save(owner, in);
        KycSubmission decided = uc.decide(owner, a.getId(), KycStatus.VERIFIED, considered(), "Dokumen lengkap", false, null);
        String memo = decided.getDecisionMemo();
        int score = decided.getRiskScore();
        TestData.In second = TestData.in();
        second.device = "SHARED";
        second.phone = "081200000040";
        KycSubmission b = save(other, second);
        assertEquals(2, b.getClusterSize());
        assertEquals(KycStatus.VERIFIED, repo.findById(a.getId()).orElseThrow().getStatus());
        assertEquals(memo, repo.findById(a.getId()).orElseThrow().getDecisionMemo());
        assertEquals(score, repo.findById(a.getId()).orElseThrow().getRiskScore());
    }

    @Test
    void summarize() {
        KycSubmission pending = save(owner, TestData.in());
        TestData.In two = high();
        KycSubmission h = save(owner, two);
        uc.decide(owner, h.getId(), KycStatus.REJECTED, considered(), "Terlalu berisiko", false, null);
        TestData.In three = TestData.in();
        three.phone = "081200000050";
        three.device = "V";
        KycSubmission v = save(owner, three);
        uc.decide(owner, v.getId(), KycStatus.VERIFIED, considered(), "Lengkap", false, null);
        KycSummary sum = uc.summarize(uc.list(owner, ListQuery.defaults()));
        assertEquals(3, sum.total());
        assertEquals(1, sum.pending());
        assertEquals(1, sum.verified());
        assertEquals(1, sum.rejected());
        assertEquals(1, sum.highRisk());
        assertTrue(sum.clustered() >= 0);
        assertEquals(KycStatus.PENDING, pending.getStatus());
    }

    @Test
    void auditTrailChecksAccess() {
        KycSubmission s = save(owner, TestData.in());
        assertThrows(ForbiddenException.class, () -> uc.auditTrail(other, s.getId()));
        assertEquals(1, uc.auditTrail(admin, s.getId()).size());
    }

    @Test
    void updateOwnPendingSubmission() {
        KycSubmission s = save(owner, TestData.in());
        TestData.In edit = TestData.in();
        edit.name = "Nama Diubah";
        edit.nik = "";
        edit.phone = "";
        edit.mutation = 90_000_000;
        edit.address = false;
        KycSubmission updated = uc.update(owner, s.getId(), edit.build());
        assertEquals("Nama Diubah", updated.getApplicantName());
        assertEquals("3201********0001", updated.getNikMasked());
        assertEquals(RiskLevel.MEDIUM, updated.getRiskLevel());
        assertEquals(3, updated.getCallQuestions().size());
        assertFalse(updated.getNarrative().isBlank());
        List<AuditLog> trail = uc.auditTrail(owner, s.getId());
        assertEquals(AuditAction.UPDATED, trail.get(trail.size() - 1).getAction());
        TestData.In invalid = TestData.in();
        invalid.name = "";
        assertThrows(ValidationException.class, () -> uc.update(owner, s.getId(), invalid.build()));
    }

    @Test
    void updateRules() {
        KycSubmission s = save(owner, TestData.in());
        assertThrows(EntityNotFoundException.class, () -> uc.update(owner, 999, TestData.in().build()));
        assertThrows(ForbiddenException.class, () -> uc.update(other, s.getId(), TestData.in().build()));
        assertThrows(ForbiddenException.class, () -> uc.update(admin, s.getId(), TestData.in().build()));
        uc.decide(owner, s.getId(), KycStatus.VERIFIED, considered(), "Dokumen lengkap", false, null);
        assertThrows(ValidationException.class, () -> uc.update(owner, s.getId(), TestData.in().build()));
    }
}
