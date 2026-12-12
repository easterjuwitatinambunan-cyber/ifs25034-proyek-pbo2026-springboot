package org.delcom.ifs25034springboot.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.PojoTester;
import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.domain.entity.*;
import org.delcom.ifs25034springboot.domain.exception.*;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;

class CoreDomainTest {

    @Test
    void passwordHasherUsesSaltedSlowHash() {
        String h1 = PasswordHasher.hash("rahasia123");
        String h2 = PasswordHasher.hash("rahasia123");
        assertTrue(h1.startsWith("pbkdf2$210000$"));
        assertFalse(h1.equals(h2));
        assertTrue(h1.length() < 255);
        assertTrue(PasswordHasher.matches("rahasia123", h1));
        assertTrue(PasswordHasher.matches("rahasia123", h2));
        assertFalse(PasswordHasher.matches("rahasia124", h1));
        assertFalse(PasswordHasher.matches(null, h1));
        assertFalse(PasswordHasher.matches("rahasia123", null));
        assertFalse(PasswordHasher.matches("rahasia123", "bukan-hash"));
        assertFalse(PasswordHasher.matches("rahasia123", "md5$210000$AAAA$AAAA"));
        assertFalse(PasswordHasher.matches("rahasia123", "pbkdf2$abc$AAAA$AAAA"));
        assertFalse(PasswordHasher.matches("rahasia123", "pbkdf2$210000$%%%$AAAA"));
        assertThrows(IllegalStateException.class,
                () -> PasswordHasher.derive("x", new byte[16], 1000, "BUKAN-ALGORITMA"));
    }

    @Test
    void piiHasher() {
        PiiHasher a = new PiiHasher("pepper-a");
        PiiHasher b = new PiiHasher("pepper-b");
        assertEquals(a.hash("0812"), a.hash("0812"));
        assertFalse(a.hash("0812").equals(b.hash("0812")));
        assertFalse(a.hash("0812").equals(a.hash("0813")));
        assertEquals(64, a.hash("0812").length());
        assertThrows(IllegalStateException.class, () -> a.hash("0812", "BUKAN-ALGORITMA"));
        assertThrows(IllegalArgumentException.class, () -> new PiiHasher(null));
        assertThrows(IllegalArgumentException.class, () -> new PiiHasher("  "));
    }

    @Test
    void authToken() {
        AuthToken tokens = new AuthToken("rahasia-sesi");
        String token = tokens.issue(42, 2_000);
        assertEquals(42, tokens.verify(token, 1_000).getAsInt());
        assertEquals(42, tokens.verify(token, 2_000).getAsInt());
        assertTrue(tokens.verify(token, 2_001).isEmpty());
        assertTrue(tokens.verify(null, 1).isEmpty());
        assertTrue(tokens.verify("a.b", 1).isEmpty());
        assertTrue(tokens.verify("42.2000.salah", 1).isEmpty());
        assertTrue(new AuthToken("rahasia-lain").verify(token, 1_000).isEmpty());
        String forgedAdmin = "1.2000." + token.substring(token.lastIndexOf('.') + 1);
        assertTrue(tokens.verify(forgedAdmin, 1_000).isEmpty());
        String badId = "abc.2000";
        assertTrue(tokens.verify(badId + "." + tokens.sign(badId), 1).isEmpty());
        String badExp = "5.xyz";
        assertTrue(tokens.verify(badExp + "." + tokens.sign(badExp), 1).isEmpty());
    }

    @Test
    void rupiah() {
        assertEquals("Rp 1,000,000.00", Rupiah.format(1_000_000));
        assertEquals("Rp 0.00", Rupiah.format(0));
    }

    @Test
    void exceptionsCarryMessages() {
        assertEquals("a", new DomainException("a").getMessage());
        assertEquals("b", new EntityNotFoundException("b").getMessage());
        assertEquals("c", new ValidationException("c").getMessage());
        assertEquals("d", new ForbiddenException("d").getMessage());
        assertTrue(new ValidationException("c") instanceof DomainException);
    }

    @Test
    void piiMasker() {
        assertEquals("3201********0001", PiiMasker.maskNik("3201234567890001"));
        assertThrows(ValidationException.class, () -> PiiMasker.maskNik(null));
        assertThrows(ValidationException.class, () -> PiiMasker.maskNik("123"));
        assertThrows(ValidationException.class, () -> PiiMasker.maskNik("32012345678900AB"));
        assertEquals("081234567890", PiiMasker.normalizePhone("0812-3456 7890"));
        assertThrows(ValidationException.class, () -> PiiMasker.normalizePhone(null));
        assertThrows(ValidationException.class, () -> PiiMasker.normalizePhone("0812"));
        assertThrows(ValidationException.class, () -> PiiMasker.normalizePhone("1234567890123456"));
    }

    @Test
    void redactDropsIdentity() {
        TestData.In in = TestData.in();
        in.alt = true;
        in.address = false;
        KycSubmission s = TestData.analyzed(in);
        RedactedProfile p = PiiMasker.redact(s, 2);
        assertEquals("Calon Nasabah #3", p.label());
        assertFalse(p.toString().contains("Budi"));
        assertFalse(p.toString().contains("3201"));
        assertFalse(p.factors().isEmpty());
        assertTrue(p.factors().stream().anyMatch(f -> f.contains("(-10)")));
        assertTrue(p.factors().stream().anyMatch(f -> f.contains("(+15)")));
        assertFalse(p.pep());
    }

    @Test
    void cashflow() {
        assertEquals(4_920_000, CashflowEstimator.netMonthly(280_000, 24, 1_800_000));
        assertEquals(0, CashflowEstimator.netMonthly(10_000, 1, 99_000));
        KycSubmission s = new KycSubmission();
        s.setDeclaredIncome(7_000_000);
        assertEquals(7_000_000, CashflowEstimator.effectiveIncome(s));
        s.setDailyRevenue(100_000);
        assertEquals(7_000_000, CashflowEstimator.effectiveIncome(s));
        s.setWorkDaysPerMonth(10);
        s.setMonthlyCost(200_000);
        assertEquals(800_000, CashflowEstimator.effectiveIncome(s));
        s.setDailyRevenue(0);
        assertEquals(7_000_000, CashflowEstimator.effectiveIncome(s));
    }

    private static KycSubmission base() {
        KycSubmission s = new KycSubmission();
        s.setDeclaredIncome(1_000_000);
        s.setExpectedMutation(1_000_000);
        s.setSegment(Segment.KARYAWAN);
        s.setOccupation("Staf");
        s.setSector("Jasa");
        s.setAddressVerifiable(true);
        return s;
    }

    private static boolean has(RiskAssessment a, String code, int points) {
        return a.factors().stream().anyMatch(f -> f.code().equals(code) && f.points() == points);
    }

    @Test
    void riskScorerMutationRatioBands() {
        KycSubmission s = base();
        assertTrue(RiskScorer.assess(s).factors().isEmpty());
        assertEquals(RiskLevel.LOW, RiskScorer.assess(s).level());
        s.setExpectedMutation(3_500_000);
        assertTrue(has(RiskScorer.assess(s), "MUTATION_RATIO", 10));
        s.setExpectedMutation(6_000_000);
        assertTrue(has(RiskScorer.assess(s), "MUTATION_RATIO", 20));
        s.setExpectedMutation(20_000_000);
        assertTrue(has(RiskScorer.assess(s), "MUTATION_RATIO", 30));
        s.setDeclaredIncome(0);
        assertTrue(has(RiskScorer.assess(s), "MUTATION_RATIO", 30));
    }

    @Test
    void riskScorerOtherFactors() {
        KycSubmission s = base();
        s.setClusterSize(2);
        assertTrue(has(RiskScorer.assess(s), "CLUSTER", 10));
        s.setClusterSize(4);
        assertTrue(has(RiskScorer.assess(s), "CLUSTER", 20));
        s.setClusterSize(1);
        s.setMutationPattern(MutationPattern.PURPOSE_MISMATCH);
        assertTrue(has(RiskScorer.assess(s), "PURPOSE_MISMATCH", 15));
        s.setMutationPattern(MutationPattern.RAPID_SMALL_DEPOSITS);
        assertTrue(has(RiskScorer.assess(s), "RAPID_SMALL_DEPOSITS", 10));
        s.setMutationPattern(MutationPattern.CONSISTENT);
        s.setAddressVerifiable(false);
        assertTrue(has(RiskScorer.assess(s), "ADDRESS_UNVERIFIED", 15));
        s.setDocSuspicious(true);
        assertTrue(has(RiskScorer.assess(s), "DOC_INDICATOR", 10));
        s.setPepRelated(true);
        assertTrue(has(RiskScorer.assess(s), "PEP", 10));
        s.setAltEvidenceComplete(true);
        assertTrue(has(RiskScorer.assess(s), "ALT_EVIDENCE", -10));
    }

    @Test
    void riskScorerClampsAtBounds() {
        KycSubmission s = base();
        s.setExpectedMutation(50_000_000);
        s.setClusterSize(5);
        s.setMutationPattern(MutationPattern.PURPOSE_MISMATCH);
        s.setAddressVerifiable(false);
        s.setDocSuspicious(true);
        s.setPepRelated(true);
        RiskAssessment max = RiskScorer.assess(s);
        assertEquals(100, max.score());
        assertEquals(RiskLevel.HIGH, max.level());

        KycSubmission low = base();
        low.setAltEvidenceComplete(true);
        assertEquals(0, RiskScorer.assess(low).score());
    }

    private static KycSubmission linked(Integer id, String phone, String device) {
        KycSubmission s = new KycSubmission();
        s.setId(id);
        s.setPhoneHash(phone);
        s.setDeviceId(device);
        return s;
    }

    @Test
    void clusterDetector() {
        KycSubmission a = linked(5, "p1", "d1");
        KycSubmission b = linked(3, "p1", "d2");
        KycSubmission c = linked(9, "p3", "d2");
        KycSubmission lone = linked(1, "p9", "d9");
        KycSubmission blank1 = linked(2, null, "");
        KycSubmission blank2 = linked(4, "  ", null);
        List<KycSubmission> all = new ArrayList<>(List.of(a, b, c, lone, blank1, blank2));
        ClusterDetector.assign(all);
        assertEquals(3, a.getClusterSize());
        assertEquals(3, b.getClusterSize());
        assertEquals(3, c.getClusterSize());
        assertEquals(3, a.getClusterId());
        assertEquals(3, c.getClusterId());
        assertEquals(1, lone.getClusterSize());
        assertEquals(null, lone.getClusterId());
        assertEquals(1, blank1.getClusterSize());
        assertEquals(1, blank2.getClusterSize());

        KycSubmission n1 = linked(null, "px", "dx");
        KycSubmission n2 = linked(null, "px", "dy");
        ClusterDetector.assign(new ArrayList<>(List.of(n1, n2)));
        assertEquals(0, n1.getClusterId());
        assertEquals(2, n2.getClusterSize());
    }

    private static KycSubmission classified(RiskLevel level, Segment seg, String occ, String sector, boolean pepRelated) {
        KycSubmission s = new KycSubmission();
        s.setRiskLevel(level);
        s.setSegment(seg);
        s.setOccupation(occ);
        s.setSector(sector);
        s.setPepRelated(pepRelated);
        return s;
    }

    @Test
    void complianceTiers() {
        ComplianceRuleEngine e = ComplianceRuleEngine.defaultEngine();
        ComplianceResult sdd = e.classify(classified(RiskLevel.LOW, Segment.GIG_ECONOMY, "Ojol", "Transportasi", false));
        assertEquals(ComplianceTier.SDD, sdd.tier());
        assertEquals(List.of(ComplianceRuleEngine.DOC_KTP), sdd.extraDocuments());
        assertTrue(sdd.reasons().isEmpty());

        ComplianceResult cdd = e.classify(classified(RiskLevel.MEDIUM, Segment.KARYAWAN, "Staf", "Jasa", false));
        assertEquals(ComplianceTier.CDD, cdd.tier());
        assertTrue(cdd.extraDocuments().contains(ComplianceRuleEngine.DOC_INCOME));

        ComplianceResult corp = e.classify(classified(RiskLevel.LOW, Segment.KORPORASI, "Direktur", "Jasa", false));
        assertEquals(ComplianceTier.CDD, corp.tier());
        assertTrue(corp.extraDocuments().stream().anyMatch(d -> d.contains("beneficial owner")));

        ComplianceResult pep = e.classify(classified(RiskLevel.LOW, Segment.KARYAWAN, "Kepala Dinas PU", "Pemerintahan", false));
        assertEquals(ComplianceTier.EDD, pep.tier());
        assertTrue(pep.extraDocuments().contains(ComplianceRuleEngine.DOC_EDD_FORM));
        assertTrue(pep.extraDocuments().stream().anyMatch(d -> d.contains("LHKPN")));

        assertEquals(ComplianceTier.EDD, e.classify(classified(RiskLevel.LOW, Segment.KARYAWAN, "Staf", "Jasa", true)).tier());
        assertEquals(ComplianceTier.EDD, e.classify(classified(RiskLevel.LOW, Segment.UMKM_QRIS, "Pemilik", "Penukaran uang", false)).tier());
        ComplianceResult high = e.classify(classified(RiskLevel.HIGH, Segment.KARYAWAN, "Staf", "Jasa", false));
        assertEquals(ComplianceTier.EDD, high.tier());
        assertEquals(1, high.extraDocuments().stream().filter(d -> d.equals("Persetujuan pejabat senior")).count());
    }

    @Test
    void complianceNullFieldsAndCustomRules() {
        KycSubmission s = classified(RiskLevel.LOW, Segment.KARYAWAN, null, null, false);
        assertFalse(ComplianceRuleEngine.isPep(s));
        assertFalse(ComplianceRuleEngine.isHighRiskSector(s));
        ComplianceRuleEngine custom = new ComplianceRuleEngine(List.of(
                new ComplianceRuleEngine.Rule("Selalu", x -> true, ComplianceTier.CDD, List.of("Dokumen X"))));
        ComplianceResult r = custom.classify(s);
        assertEquals(ComplianceTier.CDD, r.tier());
        assertTrue(r.extraDocuments().contains("Dokumen X"));
        assertEquals(List.of("Selalu"), r.reasons());
        ComplianceRuleEngine lower = new ComplianceRuleEngine(List.of(
                new ComplianceRuleEngine.Rule("Rendah", x -> true, ComplianceTier.SDD, List.of())));
        assertEquals(ComplianceTier.SDD, lower.classify(s).tier());
    }

    @Test
    void limitPolicy() {
        assertEquals(500_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.GIG_ECONOMY, 0, ComplianceTier.SDD));
        assertEquals(1_000_000, LimitPolicy.recommend(RiskLevel.HIGH, Segment.KARYAWAN, 100_000_000, ComplianceTier.EDD));
        assertEquals(5_000_000, LimitPolicy.recommend(RiskLevel.MEDIUM, Segment.KARYAWAN, 500_000_000, ComplianceTier.CDD));
        assertEquals(25_000_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.KARYAWAN, 900_000_000, ComplianceTier.SDD));
        assertEquals(100_000_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.KORPORASI, 9_000_000_000L, ComplianceTier.CDD));
        assertEquals(1_000_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.KARYAWAN, 900_000_000, ComplianceTier.EDD));
        assertEquals(1_050_000 / 50_000 * 50_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.KARYAWAN, 21_900_000, ComplianceTier.SDD));
        assertEquals(750_000, LimitPolicy.recommend(RiskLevel.LOW, Segment.KARYAWAN, 15_100_000, ComplianceTier.SDD));
    }

    @Test
    void devilsAdvocate() {
        BalancedView v = DevilsAdvocate.build(List.of(
                new RiskFactor("A", "Merah", 20, "e1"), new RiskFactor("B", "Hijau", -10, "e2"), new RiskFactor("C", "Netral", 0, "e3")));
        assertEquals(1, v.mitigations().size());
        assertEquals(1, v.redFlags().size());
        assertTrue(v.redFlags().get(0).contains("(+20)"));
        BalancedView empty = DevilsAdvocate.build(List.of());
        assertTrue(empty.mitigations().get(0).contains("Belum ada"));
        assertTrue(empty.redFlags().get(0).contains("Tidak ada red flag"));
    }

    @Test
    void decisionPolicy() {
        assertEquals(Recommendation.REVIEW_EDD, DecisionPolicy.recommend(RiskLevel.HIGH, ComplianceTier.EDD));
        assertEquals(Recommendation.REVIEW_EDD, DecisionPolicy.recommend(RiskLevel.LOW, ComplianceTier.EDD));
        assertEquals(Recommendation.APPROVE_MONITOR, DecisionPolicy.recommend(RiskLevel.MEDIUM, ComplianceTier.CDD));
        assertEquals(Recommendation.APPROVE, DecisionPolicy.recommend(RiskLevel.LOW, ComplianceTier.SDD));
        assertTrue(DecisionPolicy.isOverride(RiskLevel.LOW, ComplianceTier.SDD, KycStatus.REJECTED));
        assertTrue(DecisionPolicy.isOverride(RiskLevel.MEDIUM, ComplianceTier.CDD, KycStatus.REJECTED));
        assertFalse(DecisionPolicy.isOverride(RiskLevel.LOW, ComplianceTier.SDD, KycStatus.VERIFIED));
        assertTrue(DecisionPolicy.isOverride(RiskLevel.HIGH, ComplianceTier.EDD, KycStatus.VERIFIED));
        assertFalse(DecisionPolicy.isOverride(RiskLevel.HIGH, ComplianceTier.EDD, KycStatus.REJECTED));
        assertFalse(DecisionPolicy.isOverride(RiskLevel.LOW, ComplianceTier.EDD, KycStatus.VERIFIED));
        assertFalse(DecisionPolicy.isOverride(RiskLevel.LOW, ComplianceTier.EDD, KycStatus.REJECTED));
    }

    @Test
    void decisionMemo() {
        TestData.In in = TestData.in();
        in.occupation = "Kepala Dinas PU";
        KycSubmission s = TestData.analyzed(in);
        s.setId(7);
        s.setClusterSize(3);
        String memo = DecisionMemo.generate(s, KycStatus.VERIFIED, List.of("Faktor A"), "Alasan lengkap", "Override ok", true,
                "Petugas 1", TestData.NOW);
        assertTrue(memo.contains("KYC-7"));
        assertTrue(memo.contains("3201********0001"));
        assertFalse(memo.contains("3201234567890001"));
        assertTrue(memo.contains("3 pengajuan terhubung"));
        assertTrue(memo.contains("DISETUJUI"));
        assertTrue(memo.contains("Alasan override"));
        assertTrue(memo.contains("Sudah diperoleh"));

        KycSubmission plain = TestData.analyzed();
        plain.getRiskFactors().add(new RiskFactor("X", "Merah", 5, "e"));
        String m2 = DecisionMemo.generate(plain, KycStatus.REJECTED, List.of("A", "B"), "Alasan", null, false, "P", TestData.NOW);
        assertTrue(m2.contains("KYC--"));
        assertTrue(m2.contains("Tidak ada"));
        assertTrue(m2.contains("DITOLAK"));
        assertTrue(m2.contains("[+5]"));
        assertFalse(m2.contains("Alasan override"));
        assertFalse(m2.contains("pejabat senior:"));
        String m3 = DecisionMemo.generate(s, KycStatus.REJECTED, List.of("A"), "Alasan", "  ", false, "P", TestData.NOW);
        assertFalse(m3.contains("Alasan override"));
        assertTrue(m3.contains("Belum"));
    }

    private static RedactedProfile profile(Segment seg, MutationPattern pat, RiskLevel lvl, ComplianceTier tier, boolean pep,
                                           List<String> factors) {
        return new RedactedProfile("Calon Nasabah #1", seg, "Pekerjaan", "Sektor", 1, 2, "Tujuan", pat, 10, lvl, tier, factors, pep);
    }

    @Test
    void fallbackExplainer() {
        AiExplanation a = FallbackExplainer.explain(profile(Segment.KARYAWAN, MutationPattern.PURPOSE_MISMATCH,
                RiskLevel.LOW, ComplianceTier.SDD, false, List.of()));
        assertEquals(3, a.questions().size());
        assertTrue(a.narrative().contains("tidak ada faktor risiko"));
        assertTrue(a.questions().get(0).contains("Tujuan"));
        assertTrue(a.questions().get(1).contains("pemberi kerja"));
        assertTrue(a.questions().get(2).contains("tiga bulan"));

        AiExplanation b = FallbackExplainer.explain(profile(Segment.GIG_ECONOMY, MutationPattern.RAPID_SMALL_DEPOSITS,
                RiskLevel.HIGH, ComplianceTier.EDD, false, List.of("Faktor (+10)")));
        assertTrue(b.narrative().contains("Faktor (+10)"));
        assertTrue(b.questions().get(0).contains("setoran-setoran kecil"));
        assertTrue(b.questions().get(1).contains("bukti usaha"));
        assertTrue(b.questions().get(2).contains("dipakai pihak lain"));

        AiExplanation c = FallbackExplainer.explain(profile(Segment.KARYAWAN, MutationPattern.CONSISTENT,
                RiskLevel.LOW, ComplianceTier.EDD, true, List.of()));
        assertTrue(c.questions().get(0).contains("sumber penghasilan"));
        assertTrue(c.questions().get(2).contains("pejabat publik"));

        AiExplanation d = FallbackExplainer.explain(profile(Segment.KARYAWAN, MutationPattern.CONSISTENT,
                RiskLevel.LOW, ComplianceTier.EDD, false, List.of()));
        assertTrue(d.questions().get(2).contains("dipakai pihak lain"));
    }

    @Test
    void analyzerCreateValidation() {
        TestData.In in = TestData.in();
        KycSubmission ok = TestData.ANALYZER.create(4, in.build(), TestData.NOW);
        assertEquals(4, ok.getUserId());
        assertEquals("3201********0001", ok.getNikMasked());
        assertEquals(TestData.HASHER.hash("081234567890"), ok.getPhoneHash());
        assertEquals(KycStatus.PENDING, ok.getStatus());

        in.device = null;
        in.pattern = null;
        KycSubmission d = TestData.ANALYZER.create(4, in.build(), TestData.NOW);
        assertEquals("", d.getDeviceId());
        assertEquals(MutationPattern.CONSISTENT, d.getMutationPattern());
        in.device = "  DEV-X ";
        assertEquals("DEV-X", TestData.ANALYZER.create(4, in.build(), TestData.NOW).getDeviceId());

        assertInvalid(i -> i.name = " ");
        assertInvalid(i -> i.name = null);
        assertInvalid(i -> i.name = "x".repeat(101));
        assertInvalid(i -> i.segment = null);
        assertInvalid(i -> i.income = -1);
        assertInvalid(i -> i.mutation = 0);
        assertInvalid(i -> i.daily = -1);
        assertInvalid(i -> i.cost = -1);
        assertInvalid(i -> i.workDays = -1);
        assertInvalid(i -> i.workDays = 32);
        assertInvalid(i -> i.nik = "1");
        assertInvalid(i -> i.phone = "1");
        assertInvalid(i -> i.occupation = "");
        assertInvalid(i -> i.sector = null);
        assertInvalid(i -> i.purpose = " ");
    }

    private static void assertInvalid(java.util.function.Consumer<TestData.In> change) {
        TestData.In in = TestData.in();
        change.accept(in);
        assertThrows(ValidationException.class, () -> TestData.ANALYZER.create(1, in.build(), TestData.NOW));
    }

    @Test
    void analyzerAnalyze() {
        TestData.In in = TestData.in();
        in.segment = Segment.GIG_ECONOMY;
        in.income = 0;
        in.daily = 280_000;
        in.workDays = 24;
        in.cost = 1_800_000;
        in.mutation = 6_000_000;
        in.alt = true;
        KycSubmission s = TestData.analyzed(in);
        assertEquals(4_920_000, s.getNetCashflow());
        assertEquals(0, s.getRiskScore());
        assertEquals(ComplianceTier.SDD, s.getComplianceTier());
        assertEquals(500_000, s.getRecommendedLimit() < 500_000 ? 0 : 500_000);
        assertNotNull(s.getExtraDocuments());
    }

    @Test
    void analyzeAllUsesClusters() {
        KycAnalyzer analyzer = TestData.ANALYZER;
        List<KycSubmission> list = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            TestData.In in = TestData.in();
            in.device = "SHARED";
            in.phone = "08123456789" + i;
            list.add(TestData.ANALYZER.create(1, in.build(), TestData.NOW));
        }
        analyzer.analyzeAll(list);
        assertEquals(3, list.get(0).getClusterSize());
        assertTrue(list.get(0).getRiskFactors().stream().anyMatch(f -> f.code().equals("CLUSTER") && f.points() == 20));
    }

    @Test
    void analyzerEditKeepsIdentityWhenBlank() {
        KycSubmission s = TestData.ANALYZER.create(1, TestData.in().build(), TestData.NOW);
        String nik = s.getNikMasked();
        String phone = s.getPhoneHash();
        s.setDocPath("/uploads/lama.png");
        TestData.In edit = TestData.in();
        edit.name = "Nama Baru";
        edit.nik = "";
        edit.phone = null;
        edit.docPath = null;
        TestData.ANALYZER.edit(s, edit.build());
        assertEquals("Nama Baru", s.getApplicantName());
        assertEquals(nik, s.getNikMasked());
        assertEquals(phone, s.getPhoneHash());
        assertEquals("/uploads/lama.png", s.getDocPath());
        edit.nik = "3201999999990009";
        edit.phone = "081299999999";
        edit.docPath = "/uploads/baru.png";
        TestData.ANALYZER.edit(s, edit.build());
        assertEquals("3201********0009", s.getNikMasked());
        assertEquals(TestData.HASHER.hash("081299999999"), s.getPhoneHash());
        assertEquals("/uploads/baru.png", s.getDocPath());
        edit.name = " ";
        assertThrows(ValidationException.class, () -> TestData.ANALYZER.edit(s, edit.build()));
        assertEquals("3201********0009", s.getNikMasked());
        edit.name = "Valid";
        edit.nik = "12";
        assertThrows(ValidationException.class, () -> TestData.ANALYZER.edit(s, edit.build()));
        assertEquals("Nama Baru", s.getApplicantName());
    }

    @Test
    void enumsAndEntities() throws Exception {
        assertEquals(RiskLevel.HIGH, RiskLevel.fromScore(70));
        assertEquals(RiskLevel.MEDIUM, RiskLevel.fromScore(69));
        assertEquals(RiskLevel.MEDIUM, RiskLevel.fromScore(35));
        assertEquals(RiskLevel.LOW, RiskLevel.fromScore(34));
        assertEquals(LimitTier.MIKRO, LimitTier.of(1_000_000));
        assertEquals(LimitTier.DASAR, LimitTier.of(5_000_000));
        assertEquals(LimitTier.STANDAR, LimitTier.of(5_000_001));
        for (Segment v : Segment.values()) {
            assertNotNull(v.label());
            v.isInformal();
        }
        for (KycStatus v : KycStatus.values()) {
            assertNotNull(v.label());
        }
        for (RiskLevel v : RiskLevel.values()) {
            assertNotNull(v.label());
        }
        for (ComplianceTier v : ComplianceTier.values()) {
            assertNotNull(v.label());
        }
        for (LimitTier v : LimitTier.values()) {
            assertNotNull(v.label());
        }
        for (MutationPattern v : MutationPattern.values()) {
            assertNotNull(v.label());
        }
        for (Scenario v : Scenario.values()) {
            assertNotNull(v.label());
            assertNotNull(v.description());
        }
        for (AuditAction v : AuditAction.values()) {
            assertNotNull(v.label());
        }
        for (Recommendation v : Recommendation.values()) {
            assertNotNull(v.label());
        }
        assertEquals(2, Role.values().length);
        assertEquals(StatusFilter.ALL, ListQuery.defaults().status());

        PojoTester.exercisePojo(new KycSubmission());
        PojoTester.exercisePojo(new User());
        PojoTester.exercisePojo(new AuditLog());
        for (Class<?> r : new Class<?>[]{RiskFactor.class, RiskAssessment.class, ComplianceResult.class, BalancedView.class,
                AiExplanation.class, KycSummary.class}) {
            PojoTester.exerciseRecord(r);
        }
    }

    @Test
    void sortAndFilters() {
        KycSubmission a = new KycSubmission();
        a.setApplicantName("Zed");
        a.setCreatedAt(TestData.NOW);
        a.setRiskScore(10);
        a.setStatus(KycStatus.PENDING);
        a.setRiskLevel(RiskLevel.LOW);
        a.setComplianceTier(ComplianceTier.SDD);
        KycSubmission b = new KycSubmission();
        b.setApplicantName("andi");
        b.setCreatedAt(TestData.NOW.plusDays(1));
        b.setRiskScore(90);
        b.setStatus(KycStatus.VERIFIED);
        b.setRiskLevel(RiskLevel.HIGH);
        b.setComplianceTier(ComplianceTier.EDD);
        KycSubmission c = new KycSubmission();
        c.setStatus(KycStatus.REJECTED);
        c.setRiskLevel(RiskLevel.MEDIUM);
        c.setComplianceTier(ComplianceTier.CDD);

        assertTrue(SortOption.NEWEST_FIRST.comparator().compare(a, b) > 0);
        assertTrue(SortOption.OLDEST_FIRST.comparator().compare(a, b) < 0);
        assertTrue(SortOption.RISK_HIGH_FIRST.comparator().compare(a, b) > 0);
        assertTrue(SortOption.RISK_LOW_FIRST.comparator().compare(a, b) < 0);
        assertTrue(SortOption.NAME_AZ.comparator().compare(a, b) > 0);
        for (SortOption o : SortOption.values()) {
            assertNotNull(o.label());
        }
        assertTrue(StatusFilter.ALL.matches(a));
        assertTrue(StatusFilter.PENDING.matches(a) && !StatusFilter.PENDING.matches(b));
        assertTrue(StatusFilter.VERIFIED.matches(b));
        assertTrue(StatusFilter.REJECTED.matches(c));
        assertTrue(RiskLevelFilter.ALL.matches(a));
        assertTrue(RiskLevelFilter.HIGH.matches(b) && RiskLevelFilter.MEDIUM.matches(c) && RiskLevelFilter.LOW.matches(a));
        assertTrue(TierFilter.ALL.matches(a));
        assertTrue(TierFilter.SDD.matches(a) && TierFilter.CDD.matches(c) && TierFilter.EDD.matches(b));
        for (StatusFilter f : StatusFilter.values()) {
            assertNotNull(f.label());
        }
        for (RiskLevelFilter f : RiskLevelFilter.values()) {
            assertNotNull(f.label());
        }
        for (TierFilter f : TierFilter.values()) {
            assertNotNull(f.label());
        }
    }
}
