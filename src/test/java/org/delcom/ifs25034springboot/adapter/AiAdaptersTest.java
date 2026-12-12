package org.delcom.ifs25034springboot.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.domain.PiiMasker;
import org.delcom.ifs25034springboot.domain.entity.*;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.junit.jupiter.api.Test;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

class AiAdaptersTest {

    // ---------- InMemoryKycAiService ----------
    @Test
    void inMemoryAiProducesValidProfilesForAllScenarios() {
        InMemoryKycAiService ai = new InMemoryKycAiService();
        for (Scenario sc : Scenario.values()) {
            List<KycInput> list = ai.generateProfiles(sc, 8, "");
            assertEquals(8, list.size());
            for (KycInput in : list) {
                KycSubmission s = TestData.ANALYZER.create(1, in, TestData.NOW);
                assertEquals(16, in.nik().length());
                assertNotNull(s.getNikMasked());
            }
        }
        List<KycInput> first = new InMemoryKycAiService().generateProfiles(Scenario.MIXED, 4, "");
        assertEquals(Segment.KARYAWAN, first.get(0).segment());
        assertEquals(Segment.GIG_ECONOMY, first.get(1).segment());
        assertEquals(Segment.UMKM_QRIS, first.get(2).segment());
        assertEquals(MutationPattern.RAPID_SMALL_DEPOSITS, first.get(3).mutationPattern());
        InMemoryKycAiService again = new InMemoryKycAiService();
        String n1 = again.generateProfiles(Scenario.INFORMAL, 1, "").get(0).applicantName();
        String n2 = again.generateProfiles(Scenario.INFORMAL, 1, "").get(0).applicantName();
        assertFalse(n1.equals(n2));
        List<KycInput> mule = new InMemoryKycAiService().generateProfiles(Scenario.MULE_NETWORK, 4, "");
        assertEquals(mule.get(0).deviceId(), mule.get(3).deviceId());
        assertEquals(mule.get(0).phone(), mule.get(2).phone());
        assertTrue(mule.get(2).docSuspicious());
    }

    @Test
    void inMemoryExplain() {
        TestData.In in = TestData.in();
        RedactedProfile p = PiiMasker.redact(TestData.analyzed(in), 0);
        List<AiExplanation> out = new InMemoryKycAiService().explain(List.of(p));
        assertEquals(1, out.size());
        assertEquals(3, out.get(0).questions().size());
    }

    // ---------- OpenAiKycService ----------
    private static String chatResponse(String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("content", content);
        Map<String, Object> choice = new LinkedHashMap<>();
        choice.put("message", message);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("choices", List.of(choice));
        return MiniJson.write(root);
    }

    private static class Recorder implements HttpSender {
        String url;
        String token;
        String body;
        String reply;

        Recorder(String reply) {
            this.reply = reply;
        }

        @Override
        public String post(String url, String bearerToken, String jsonBody) {
            this.url = url;
            this.token = bearerToken;
            this.body = jsonBody;
            return reply;
        }
    }

    @Test
    void generateProfilesMapsFieldsDefensively() {
        String json = "```json\n[{\"applicantName\":\"Ani\",\"nik\":\"3201234567890001\",\"phone\":\"081234567890\",\"deviceId\":\"D1\","
                + "\"addressVerifiable\":\"TRUE\",\"segment\":\"umkm_qris\",\"occupation\":\"Pedagang\",\"sector\":\"Dagang\","
                + "\"declaredIncome\":\"Rp 5.000.000\",\"expectedMutation\":9000000.0,\"accountPurpose\":\"Usaha\","
                + "\"mutationPattern\":\"ANEH\",\"dailyRevenue\":500000,\"workDaysPerMonth\":26,\"monthlyCost\":\"\","
                + "\"altEvidenceComplete\":true,\"docSuspicious\":\"no\",\"pepRelated\":null}, 42, "
                + "{\"segment\":7,\"declaredIncome\":\"99999999999999999999\",\"workDaysPerMonth\":true}]\n```";
        Recorder rec = new Recorder(chatResponse(json));
        OpenAiKycService ai = new OpenAiKycService(rec, "https://ai.example/api/v1/", "kunci", "model-x");
        List<KycInput> out = ai.generateProfiles(Scenario.INFORMAL, 2, "  fokus pengemudi ojol  ");
        assertEquals("https://ai.example/api/v1/chat/completions", rec.url);
        assertTrue(rec.body.contains("fokus pengemudi ojol"));
        assertEquals("kunci", rec.token);
        assertTrue(rec.body.contains("\"model\":\"model-x\""));
        assertEquals(2, out.size());
        KycInput a = out.get(0);
        assertEquals("Ani", a.applicantName());
        assertTrue(a.addressVerifiable());
        assertEquals(Segment.UMKM_QRIS, a.segment());
        assertEquals(5_000_000, a.declaredIncome());
        assertEquals(9_000_000, a.expectedMutation());
        assertEquals(MutationPattern.CONSISTENT, a.mutationPattern());
        assertEquals(0, a.monthlyCost());
        assertTrue(a.altEvidenceComplete());
        assertFalse(a.docSuspicious());
        assertFalse(a.pepRelated());
        KycInput b = out.get(1);
        assertEquals(Segment.KARYAWAN, b.segment());
        assertEquals(0, b.declaredIncome());
        assertEquals(0, b.workDaysPerMonth());
        assertEquals("", b.applicantName());
    }

    @Test
    void endpointWithoutTrailingSlash() {
        Recorder rec = new Recorder(chatResponse("[]"));
        new OpenAiKycService(rec, "https://ai.example/v1", "k", "m").generateProfiles(Scenario.MIXED, 1, null);
        assertEquals("https://ai.example/v1/chat/completions", rec.url);
        assertFalse(rec.body.contains("Instruksi tambahan"));
    }

    @Test
    void generateRequiresArray() {
        OpenAiKycService ai = new OpenAiKycService(new Recorder(chatResponse("{\"a\":1}")), "https://x", "k", "m");
        assertThrows(DomainException.class, () -> ai.generateProfiles(Scenario.MIXED, 1, ""));
    }

    @Test
    void explainSendsOnlyRedactedDataAndParsesAnswer() {
        TestData.In in = TestData.in();
        in.name = "Nama Sangat Rahasia";
        in.nik = "3201999999990001";
        in.alt = true;
        RedactedProfile p = PiiMasker.redact(TestData.analyzed(in), 0);
        String answer = "[{\"narrative\":\"Ringkas\",\"questions\":[\"a\",null,\"c\"]}, \"bukan-objek\"]";
        Recorder rec = new Recorder(chatResponse(answer));
        List<AiExplanation> out = new OpenAiKycService(rec, "https://x", "k", "m").explain(List.of(p, p));
        assertFalse(rec.body.contains("Rahasia"));
        assertFalse(rec.body.contains("3201999999990001"));
        assertTrue(rec.body.contains("Calon Nasabah #1"));
        assertEquals(2, out.size());
        assertEquals("Ringkas", out.get(0).narrative());
        assertEquals(List.of("a", "", "c"), out.get(0).questions());
        assertEquals("", out.get(1).narrative());
        assertTrue(out.get(1).questions().isEmpty());
    }

    @Test
    void explainRequiresArray() {
        OpenAiKycService ai = new OpenAiKycService(new Recorder(chatResponse("{}")), "https://x", "k", "m");
        assertThrows(DomainException.class, () -> ai.explain(List.of()));
    }

    @Test
    void extractContentRejectsMalformedResponses() {
        assertEquals("ok", OpenAiKycService.extractContent(chatResponse("ok")));
        for (String bad : new String[]{"[]", "{}", "{\"choices\":[]}", "{\"choices\":[1]}", "{\"choices\":[{}]}",
                "{\"choices\":[{\"message\":{}}]}", "{\"choices\":[{\"message\":{\"content\":5}}]}", "{\"choices\":5}"}) {
            assertThrows(DomainException.class, () -> OpenAiKycService.extractContent(bad));
        }
    }

    @Test
    void cleanStripsMarkdownFences() {
        assertEquals("[1]", OpenAiKycService.clean("[1]"));
        assertEquals("[1]", OpenAiKycService.clean("```json\n[1]\n```"));
        assertEquals("[1]", OpenAiKycService.clean("```\n[1]"));
        assertEquals("", OpenAiKycService.clean("```"));
    }

    @Test
    void helperFunctions() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", 7);
        m.put("s", "12abc3");
        m.put("t", "x".repeat(3));
        m.put("big", "1234567890123456");
        m.put("flag", Boolean.TRUE);
        m.put("text", "true ");
        m.put("other", new Object());
        assertEquals(7, OpenAiKycService.lng(m, "n"));
        assertEquals(123, OpenAiKycService.lng(m, "s"));
        assertEquals(0, OpenAiKycService.lng(m, "t"));
        assertEquals(0, OpenAiKycService.lng(m, "big"));
        assertEquals(0, OpenAiKycService.lng(m, "other"));
        assertEquals(0, OpenAiKycService.lng(m, "absent"));
        assertTrue(OpenAiKycService.bool(m, "flag"));
        assertTrue(OpenAiKycService.bool(m, "text"));
        assertFalse(OpenAiKycService.bool(m, "t"));
        assertFalse(OpenAiKycService.bool(m, "other"));
        assertEquals("", OpenAiKycService.str(m, "absent"));
        assertEquals("7", OpenAiKycService.str(m, "n"));
        assertEquals(Segment.GIG_ECONOMY, OpenAiKycService.enumOf(Segment.class, " gig_economy ", Segment.KARYAWAN));
        assertEquals(Segment.KARYAWAN, OpenAiKycService.enumOf(Segment.class, "tidak", Segment.KARYAWAN));
        assertEquals(Segment.KARYAWAN, OpenAiKycService.enumOf(Segment.class, 3, Segment.KARYAWAN));
        assertTrue(OpenAiKycService.strings("bukan list").isEmpty());
        assertEquals(List.of("a", ""), OpenAiKycService.strings(new ArrayList<>(java.util.Arrays.asList("a", null))));
        assertNotNull(OpenAiKycService.SYSTEM_EXPLAIN);
        assertNotNull(OpenAiKycService.SYSTEM_GENERATE);
    }

    // ---------- JdkHttpSender ----------
    @Test
    void jdkHttpSenderTalksToLocalServer() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> auth = new AtomicReference<>();
        AtomicReference<String> received = new AtomicReference<>();
        server.createContext("/ok", ex -> {
            auth.set(ex.getRequestHeaders().getFirst("Authorization"));
            received.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"hasil\":1}".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, body.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(body);
            }
        });
        server.createContext("/gagal", ex -> {
            ex.sendResponseHeaders(500, -1);
            ex.close();
        });
        server.start();
        int port = server.getAddress().getPort();
        JdkHttpSender sender = new JdkHttpSender(Duration.ofSeconds(5));
        try {
            assertEquals("{\"hasil\":1}", sender.post("http://127.0.0.1:" + port + "/ok", "rahasia", "{\"a\":1}"));
            assertEquals("Bearer rahasia", auth.get());
            assertEquals("{\"a\":1}", received.get());
            DomainException ex = assertThrows(DomainException.class, () -> sender.post("http://127.0.0.1:" + port + "/gagal", "k", "{}"));
            assertTrue(ex.getMessage().contains("500"));
        } finally {
            server.stop(0);
        }
        assertThrows(DomainException.class, () -> sender.post("http://127.0.0.1:" + port + "/ok", "k", "{}"));
        Thread.currentThread().interrupt();
        try {
            assertThrows(DomainException.class, () -> sender.post("http://127.0.0.1:1/x", "k", "{}"));
        } finally {
            Thread.interrupted();
        }
    }
}
