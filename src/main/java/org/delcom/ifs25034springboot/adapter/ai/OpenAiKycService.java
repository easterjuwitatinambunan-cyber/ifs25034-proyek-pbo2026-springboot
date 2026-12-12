package org.delcom.ifs25034springboot.adapter.ai;

import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.repository.IKycAiService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Adapter AI untuk server yang kompatibel dengan OpenAI (POST {OPENAI_ENDPOINT}/chat/completions).
 * Hanya profil teranonimkan yang dikirim pada explain(); skor tidak pernah diminta dari AI.
 */
public class OpenAiKycService implements IKycAiService {
    static final String SYSTEM_GENERATE = "Anda adalah generator data SIMULASI untuk pelatihan sistem KYC perbankan Indonesia. "
            + "Semua nama, NIK, nomor telepon, dan alamat harus FIKTIF. Balas HANYA dengan JSON array, tanpa teks lain.";
    static final String SYSTEM_EXPLAIN = "Anda adalah asisten analis kepatuhan bank. Anda menerima profil calon nasabah yang sudah "
            + "dianonimkan beserta skor risiko yang dihitung sistem. Jangan mengubah skor. Balas HANYA dengan JSON array "
            + "yang urutannya sama dengan masukan.";

    private final HttpSender sender;
    private final String endpoint;
    private final String apiKey;
    private final String model;

    public OpenAiKycService(HttpSender sender, String endpoint, String apiKey, String model) {
        this.sender = sender;
        this.endpoint = endpoint;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<KycInput> generateProfiles(Scenario scenario, int count, String prompt) {
        String user = "Buat " + count + " data calon nasabah untuk skenario \"" + scenario.label() + "\": "
                + scenario.description() + " Setiap elemen berupa objek dengan kunci: applicantName (string), "
                + "nik (16 digit angka fiktif), phone (angka 10-13 digit), deviceId (string, boleh kosong), "
                + "addressVerifiable (boolean), segment (GIG_ECONOMY|UMKM_QRIS|KARYAWAN|KORPORASI), occupation, sector, "
                + "declaredIncome (integer rupiah per bulan, 0 jika tanpa slip gaji), expectedMutation (integer rupiah mutasi "
                + "masuk per bulan), accountPurpose, mutationPattern (CONSISTENT|PURPOSE_MISMATCH|RAPID_SMALL_DEPOSITS), "
                + "dailyRevenue (integer, 0 jika tidak relevan), workDaysPerMonth (0-31), monthlyCost (integer), "
                + "altEvidenceComplete (boolean), docSuspicious (boolean), pepRelated (boolean). "
                + "Untuk skenario jaringan penampung, beberapa elemen harus berbagi phone atau deviceId yang sama."
                + (prompt == null || prompt.isBlank() ? "" : " Instruksi tambahan dari petugas (hanya memengaruhi isi data simulasi): " + prompt.trim());
        Object root = MiniJson.parse(clean(chat(SYSTEM_GENERATE, user)));
        if (!(root instanceof List<?> items)) {
            throw new DomainException("AI harus mengembalikan array JSON");
        }
        List<KycInput> out = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> m) {
                out.add(toInput(m));
            }
        }
        return out;
    }

    @Override
    public List<AiExplanation> explain(List<RedactedProfile> profiles) {
        List<Object> payload = new ArrayList<>();
        for (int i = 0; i < profiles.size(); i++) {
            RedactedProfile p = profiles.get(i);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("index", i);
            m.put("label", p.label());
            m.put("segment", p.segment().name());
            m.put("occupation", p.occupation());
            m.put("sector", p.sector());
            m.put("declaredIncome", p.declaredIncome());
            m.put("expectedMutation", p.expectedMutation());
            m.put("accountPurpose", p.purpose());
            m.put("mutationPattern", p.pattern().name());
            m.put("riskScore", p.riskScore());
            m.put("riskLevel", p.level().name());
            m.put("complianceTier", p.tier().name());
            m.put("pep", p.pep());
            m.put("riskFactors", p.factors());
            payload.add(m);
        }
        String user = "Untuk setiap profil, tulis 'narrative' (2-3 kalimat Indonesia yang menjelaskan mengapa skor dan jalur "
                + "tersebut) dan 'questions' (tepat 3 pertanyaan verifikasi silang spesifik untuk video call). "
                + "Balas array objek {\"narrative\": string, \"questions\": [string, string, string]}. Profil: "
                + MiniJson.write(payload);
        Object root = MiniJson.parse(clean(chat(SYSTEM_EXPLAIN, user)));
        if (!(root instanceof List<?> items)) {
            throw new DomainException("AI harus mengembalikan array JSON");
        }
        List<AiExplanation> out = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> m) {
                out.add(new AiExplanation(str(m, "narrative"), strings(m.get("questions"))));
            } else {
                out.add(new AiExplanation("", List.of()));
            }
        }
        return out;
    }

    private String chat(String system, String user) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.7);
        body.put("messages", List.of(
                Map.of("role", "system", "content", system),
                Map.of("role", "user", "content", user)));
        String base = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        return extractContent(sender.post(base + "/chat/completions", apiKey, MiniJson.write(body)));
    }

    static String extractContent(String response) {
        Object root = MiniJson.parse(response);
        if (root instanceof Map<?, ?> m
                && m.get("choices") instanceof List<?> choices && !choices.isEmpty()
                && choices.get(0) instanceof Map<?, ?> choice
                && choice.get("message") instanceof Map<?, ?> message
                && message.get("content") instanceof String text) {
            return text;
        }
        throw new DomainException("Respons AI tidak valid");
    }

    /** Membuang pagar kode markdown (```json ... ```) bila model menambahkannya. */
    static String clean(String content) {
        String t = content.trim();
        if (t.startsWith("```")) {
            int newline = t.indexOf('\n');
            t = newline < 0 ? "" : t.substring(newline + 1);
            int end = t.lastIndexOf("```");
            if (end >= 0) {
                t = t.substring(0, end);
            }
        }
        return t.trim();
    }

    static KycInput toInput(Map<?, ?> m) {
        return new KycInput(
                str(m, "applicantName"), str(m, "nik"), str(m, "phone"), str(m, "deviceId"),
                bool(m, "addressVerifiable"),
                enumOf(Segment.class, m.get("segment"), Segment.KARYAWAN),
                str(m, "occupation"), str(m, "sector"),
                lng(m, "declaredIncome"), lng(m, "expectedMutation"), str(m, "accountPurpose"),
                enumOf(MutationPattern.class, m.get("mutationPattern"), MutationPattern.CONSISTENT),
                lng(m, "dailyRevenue"), (int) lng(m, "workDaysPerMonth"), lng(m, "monthlyCost"),
                bool(m, "altEvidenceComplete"), bool(m, "docSuspicious"), bool(m, "pepRelated"), null);
    }

    static String str(Map<?, ?> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : v.toString();
    }

    static long lng(Map<?, ?> m, String key) {
        Object v = m.get(key);
        if (v instanceof Number n) {
            return n.longValue();
        }
        if (v instanceof String s) {
            String digits = s.replaceAll("[^0-9]", "");
            return digits.isEmpty() || digits.length() > 15 ? 0 : Long.parseLong(digits);
        }
        return 0;
    }

    static boolean bool(Map<?, ?> m, String key) {
        Object v = m.get(key);
        if (v instanceof Boolean b) {
            return b;
        }
        return v instanceof String s && "true".equalsIgnoreCase(s.trim());
    }

    static <E extends Enum<E>> E enumOf(Class<E> type, Object value, E fallback) {
        if (value instanceof String s) {
            try {
                return Enum.valueOf(type, s.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                return fallback;
            }
        }
        return fallback;
    }

    static List<String> strings(Object value) {
        List<String> out = new ArrayList<>();
        if (value instanceof List<?> items) {
            for (Object item : items) {
                out.add(item == null ? "" : item.toString());
            }
        }
        return out;
    }
}
