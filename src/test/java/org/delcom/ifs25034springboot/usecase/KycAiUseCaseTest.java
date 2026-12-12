package org.delcom.ifs25034springboot.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.adapter.ai.InMemoryKycAiService;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryKycRepository;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.entity.*;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.delcom.ifs25034springboot.domain.repository.IKycAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

class KycAiUseCaseTest {
    private final User actor = TestData.user(1, Role.USER);
    private InMemoryKycRepository repo;
    private KycAnalyzer analyzer;
    private Clock clock;

    @BeforeEach
    void setUp() {
        repo = new InMemoryKycRepository();
        analyzer = TestData.ANALYZER;
        clock = Clock.fixed(Instant.parse("2026-12-01T02:00:00Z"), ZoneId.of("UTC"));
    }

    /** AI tiruan yang bisa diatur untuk menguji validasi keluaran. */
    private static class StubAi implements IKycAiService {
        List<KycInput> profiles = new ArrayList<>();
        Function<List<RedactedProfile>, List<AiExplanation>> explainer = p -> null;
        List<RedactedProfile> seen;
        String lastPrompt;

        @Override
        public List<KycInput> generateProfiles(Scenario scenario, int count, String prompt) {
            lastPrompt = prompt;
            return profiles;
        }

        @Override
        public List<AiExplanation> explain(List<RedactedProfile> p) {
            seen = p;
            return explainer.apply(p);
        }
    }

    private KycAiUseCase useCase(IKycAiService ai) {
        return new KycAiUseCase(ai, repo, analyzer, clock);
    }

    @Test
    void generateEveryScenarioWithoutPersisting() {
        KycAiUseCase uc = useCase(new InMemoryKycAiService());
        for (Scenario sc : Scenario.values()) {
            List<KycSubmission> list = uc.generate(actor, sc, 4, "");
            assertEquals(4, list.size());
            for (KycSubmission s : list) {
                assertFalse(s.getNarrative().isBlank());
                assertEquals(3, s.getCallQuestions().size());
                assertEquals(actor.getId(), s.getUserId());
            }
        }
        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void muleScenarioProducesClusterAndHighRisk() {
        List<KycSubmission> list = useCase(new InMemoryKycAiService()).generate(actor, Scenario.MULE_NETWORK, 4, "");
        assertTrue(list.stream().allMatch(s -> s.getClusterSize() == 4));
        assertTrue(list.stream().allMatch(s -> s.getRiskLevel() == RiskLevel.HIGH));
        assertTrue(list.stream().allMatch(s -> s.getComplianceTier() == ComplianceTier.EDD));
    }

    @Test
    void pepAndInformalScenarios() {
        List<KycSubmission> pep = useCase(new InMemoryKycAiService()).generate(actor, Scenario.PEP_CORPORATE, 4, "");
        assertTrue(pep.stream().allMatch(s -> s.getComplianceTier() == ComplianceTier.EDD));
        List<KycSubmission> informal = useCase(new InMemoryKycAiService()).generate(actor, Scenario.INFORMAL, 4, "");
        assertTrue(informal.stream().allMatch(s -> s.getNetCashflow() > 0));
        assertTrue(informal.stream().allMatch(s -> s.getComplianceTier() == ComplianceTier.SDD));
    }

    @Test
    void generateValidatesArguments() {
        KycAiUseCase uc = useCase(new InMemoryKycAiService());
        assertThrows(ValidationException.class, () -> uc.generate(actor, null, 3, ""));
        assertThrows(ValidationException.class, () -> uc.generate(actor, Scenario.MIXED, 0, ""));
        assertThrows(ValidationException.class, () -> uc.generate(actor, Scenario.MIXED, KycAiUseCase.MAX_COUNT + 1, ""));
        StubAi stub = new StubAi();
        stub.profiles = null;
        assertThrows(ValidationException.class, () -> useCase(stub).generate(actor, Scenario.MIXED, 2, ""));
        stub.profiles = new ArrayList<>();
        assertThrows(ValidationException.class, () -> useCase(stub).generate(actor, Scenario.MIXED, 2, ""));
    }

    @Test
    void limitsToRequestedCountAndRedactsBeforeExplain() {
        StubAi stub = new StubAi();
        for (int i = 0; i < 3; i++) {
            TestData.In in = TestData.in();
            in.name = "Rahasia Nama" + i;
            in.phone = "08123456789" + i;
            stub.profiles.add(in.build());
        }
        List<KycSubmission> list = useCase(stub).generate(actor, Scenario.MIXED, 2, "");
        assertEquals(2, list.size());
        assertEquals(2, stub.seen.size());
        assertFalse(stub.seen.toString().contains("Rahasia"));
        assertFalse(stub.seen.toString().contains("3201234567890001"));
        assertEquals("Calon Nasabah #1", stub.seen.get(0).label());
    }

    @Test
    void validAiExplanationIsUsed() {
        StubAi stub = new StubAi();
        stub.profiles.add(TestData.in().build());
        stub.explainer = p -> List.of(new AiExplanation("  Narasi dari AI  ", List.of("Q1?", "Q2?", "Q3?")));
        KycSubmission s = useCase(stub).generate(actor, Scenario.MIXED, 1, "").get(0);
        assertEquals("Narasi dari AI", s.getNarrative());
        assertEquals(List.of("Q1?", "Q2?", "Q3?"), s.getCallQuestions());
    }

    @Test
    void invalidAiExplanationFallsBack() {
        StubAi stub = new StubAi();
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        List<AiExplanation> bad = new ArrayList<>();
        bad.add(new AiExplanation(null, List.of("a", "b", "c")));
        bad.add(new AiExplanation("  ", List.of("a", "b", "c")));
        bad.add(new AiExplanation("Narasi", null));
        bad.add(new AiExplanation("Narasi", List.of("a", "b")));
        List<String> withBlank = new ArrayList<>(List.of("a", "b"));
        withBlank.add(" ");
        bad.add(new AiExplanation("Narasi", withBlank));
        List<String> withNull = new ArrayList<>(List.of("a", "b"));
        withNull.add(null);
        bad.add(new AiExplanation("Narasi", withNull));
        stub.explainer = p -> bad;
        List<KycSubmission> out = useCase(stub).generate(actor, Scenario.MIXED, 6, "");
        for (KycSubmission s : out) {
            assertFalse(s.getNarrative().isBlank());
            assertEquals(3, s.getCallQuestions().size());
            assertTrue(s.getCallQuestions().stream().noneMatch(q -> q == null || q.isBlank()));
        }
        assertEquals("Narasi", out.get(2).getNarrative());
        assertFalse(out.get(0).getNarrative().equals("Narasi"));
    }

    @Test
    void shortOrNullExplanationListsFallBack() {
        StubAi stub = new StubAi();
        stub.profiles.add(TestData.in().build());
        stub.profiles.add(TestData.in().build());
        stub.explainer = p -> List.of(new AiExplanation("Satu", List.of("a", "b", "c")));
        List<KycSubmission> out = useCase(stub).generate(actor, Scenario.MIXED, 2, "");
        assertEquals("Satu", out.get(0).getNarrative());
        assertFalse(out.get(1).getNarrative().equals("Satu"));
        stub.explainer = p -> null;
        assertEquals(3, useCase(stub).generate(actor, Scenario.MIXED, 2, "").get(1).getCallQuestions().size());
    }

    @Test
    void aiFailureOnExplainFallsBack() {
        StubAi stub = new StubAi();
        stub.profiles.add(TestData.in().build());
        stub.explainer = p -> {
            throw new DomainException("server AI mati");
        };
        KycSubmission s = useCase(stub).generate(actor, Scenario.MIXED, 1, "").get(0);
        assertFalse(s.getNarrative().isBlank());
        assertEquals(3, s.getCallQuestions().size());
    }

    @Test
    void analyzeSingleConsidersExistingSubmissions() {
        TestData.In existing = TestData.in();
        existing.device = "SAMA";
        existing.phone = "081200000001";
        KycSubmission stored = TestData.ANALYZER.create(2, existing.build(), TestData.NOW);
        repo.save(stored);
        TestData.In fresh = TestData.in();
        fresh.device = "SAMA";
        fresh.phone = "081200000002";
        KycSubmission s = useCase(new InMemoryKycAiService()).analyze(actor, fresh.build());
        assertEquals(2, s.getClusterSize());
        assertEquals(1, repo.findAll().size());
        assertEquals(3, s.getCallQuestions().size());
        TestData.In invalid = TestData.in();
        invalid.name = "";
        assertThrows(ValidationException.class, () -> useCase(new InMemoryKycAiService()).analyze(actor, invalid.build()));
    }

    @Test
    void promptIsTrimmedForwardedAndLimited() {
        StubAi stub = new StubAi();
        stub.profiles.add(TestData.in().build());
        useCase(stub).generate(actor, Scenario.MIXED, 1, "  fokus ojol  ");
        assertEquals("fokus ojol", stub.lastPrompt);
        useCase(stub).generate(actor, Scenario.MIXED, 1, null);
        assertEquals("", stub.lastPrompt);
        String tooLong = "x".repeat(KycAiUseCase.MAX_PROMPT + 1);
        assertThrows(ValidationException.class, () -> useCase(stub).generate(actor, Scenario.MIXED, 1, tooLong));
    }

    @Test
    void invalidAiItemsAreDropped() {
        StubAi stub = new StubAi();
        TestData.In bad = TestData.in();
        bad.nik = "123";
        stub.profiles.add(bad.build());
        stub.profiles.add(TestData.in().build());
        List<KycSubmission> out = useCase(stub).generate(actor, Scenario.MIXED, 2, "");
        assertEquals(1, out.size());
        stub.profiles.remove(1);
        assertThrows(ValidationException.class, () -> useCase(stub).generate(actor, Scenario.MIXED, 1, ""));
    }

    @Test
    void reExplainRefreshesPendingOwnSubmission() {
        KycSubmission s = TestData.ANALYZER.create(actor.getId(), TestData.in().build(), TestData.NOW);
        s.setNarrative("lama");
        repo.save(s);
        StubAi stub = new StubAi();
        stub.explainer = p -> List.of(new AiExplanation("Narasi segar", List.of("a?", "b?", "c?")));
        KycSubmission out = useCase(stub).reExplain(actor, s.getId());
        assertEquals("Narasi segar", out.getNarrative());
        assertEquals("Narasi segar", repo.findById(s.getId()).orElseThrow().getNarrative());
        assertThrows(EntityNotFoundException.class, () -> useCase(stub).reExplain(actor, 999));
        assertThrows(ForbiddenException.class, () -> useCase(stub).reExplain(TestData.user(2, Role.USER), s.getId()));
        s.setStatus(KycStatus.VERIFIED);
        assertThrows(ValidationException.class, () -> useCase(stub).reExplain(actor, s.getId()));
    }
}
