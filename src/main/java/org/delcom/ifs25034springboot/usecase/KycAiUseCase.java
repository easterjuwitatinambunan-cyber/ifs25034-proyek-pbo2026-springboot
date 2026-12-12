package org.delcom.ifs25034springboot.usecase;

import org.delcom.ifs25034springboot.domain.FallbackExplainer;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.PiiMasker;
import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.delcom.ifs25034springboot.domain.repository.IKycAiService;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Orkestrasi AI. Skor dan jalur selalu dihitung domain; AI hanya membuat data simulasi serta narasi dan
 * pertanyaan untuk profil yang sudah dianonimkan. Keluaran AI divalidasi, dan bila tidak sesuai dipakai cadangan deterministik.
 */
public class KycAiUseCase {
    public static final int MAX_COUNT = 8;
    public static final int MAX_PROMPT = 300;

    private final IKycAiService ai;
    private final IKycRepository repo;
    private final KycAnalyzer analyzer;
    private final Clock clock;

    public KycAiUseCase(IKycAiService ai, IKycRepository repo, KycAnalyzer analyzer, Clock clock) {
        this.ai = ai;
        this.repo = repo;
        this.analyzer = analyzer;
        this.clock = clock;
    }

    /** Menghasilkan pengajuan simulasi (BELUM disimpan) untuk ditampilkan sebagai preview. Item AI yang tidak valid dibuang. */
    public List<KycSubmission> generate(User actor, Scenario scenario, int count, String prompt) {
        if (scenario == null) {
            throw new ValidationException("Skenario wajib dipilih");
        }
        if (count < 1 || count > MAX_COUNT) {
            throw new ValidationException("Jumlah data harus 1-" + MAX_COUNT);
        }
        if (prompt != null && prompt.length() > MAX_PROMPT) {
            throw new ValidationException("Instruksi tambahan maksimal " + MAX_PROMPT + " karakter");
        }
        List<KycInput> inputs = ai.generateProfiles(scenario, count, prompt == null ? "" : prompt.trim());
        if (inputs == null || inputs.isEmpty()) {
            throw new ValidationException("AI tidak mengembalikan data");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<KycSubmission> created = new ArrayList<>();
        for (KycInput in : inputs.stream().limit(count).toList()) {
            try {
                created.add(analyzer.create(actor.getId(), in, now));
            } catch (ValidationException e) {
                // item dari AI yang tidak memenuhi aturan dibuang, sisanya tetap dipakai
                continue;
            }
        }
        if (created.isEmpty()) {
            throw new ValidationException("AI tidak mengembalikan data yang valid");
        }
        return finish(created);
    }

    /** Menganalisis satu pengajuan manual (BELUM disimpan). */
    public KycSubmission analyze(User actor, KycInput input) {
        List<KycSubmission> created = new ArrayList<>();
        created.add(analyzer.create(actor.getId(), input, LocalDateTime.now(clock)));
        return finish(created).get(0);
    }

    /** Membuat ulang narasi dan pertanyaan AI untuk berkas milik sendiri yang masih menunggu (mis. setelah diedit). */
    public KycSubmission reExplain(User actor, int id) {
        KycSubmission s = repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Berkas tidak ditemukan"));
        if (!s.getUserId().equals(actor.getId())) {
            throw new ForbiddenException("Hanya pemilik berkas yang dapat memperbarui analisis");
        }
        if (s.getStatus() != KycStatus.PENDING) {
            throw new ValidationException("Berkas yang sudah diputuskan tidak dapat dianalisis ulang");
        }
        List<KycSubmission> one = new ArrayList<>();
        one.add(s);
        attachExplanations(one);
        return repo.save(s);
    }

    private List<KycSubmission> finish(List<KycSubmission> created) {
        List<KycSubmission> all = new ArrayList<>(repo.findAll());
        all.addAll(created);
        analyzer.analyzeAll(all);
        attachExplanations(created);
        return created;
    }

    private void attachExplanations(List<KycSubmission> created) {
        List<RedactedProfile> redacted = new ArrayList<>();
        for (int i = 0; i < created.size(); i++) {
            redacted.add(PiiMasker.redact(created.get(i), i));
        }
        List<AiExplanation> explanations;
        try {
            explanations = ai.explain(redacted);
        } catch (DomainException e) {
            explanations = null;
        }
        for (int i = 0; i < created.size(); i++) {
            AiExplanation fallback = FallbackExplainer.explain(redacted.get(i));
            AiExplanation candidate = (explanations != null && i < explanations.size()) ? explanations.get(i) : null;
            KycSubmission s = created.get(i);
            s.setNarrative(validNarrative(candidate) ? candidate.narrative().trim() : fallback.narrative());
            s.setCallQuestions(validQuestions(candidate) ? new ArrayList<>(candidate.questions()) : fallback.questions());
        }
    }

    private static boolean validNarrative(AiExplanation e) {
        return e != null && e.narrative() != null && !e.narrative().isBlank();
    }

    private static boolean validQuestions(AiExplanation e) {
        return e != null && e.questions() != null && e.questions().size() == 3
                && e.questions().stream().noneMatch(q -> q == null || q.isBlank());
    }
}
