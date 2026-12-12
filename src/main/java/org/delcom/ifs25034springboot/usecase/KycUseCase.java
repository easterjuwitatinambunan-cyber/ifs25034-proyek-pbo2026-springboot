package org.delcom.ifs25034springboot.usecase;

import org.delcom.ifs25034springboot.domain.ClusterDetector;
import org.delcom.ifs25034springboot.domain.DecisionMemo;
import org.delcom.ifs25034springboot.domain.DecisionPolicy;
import org.delcom.ifs25034springboot.domain.FallbackExplainer;
import org.delcom.ifs25034springboot.domain.PiiMasker;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.AuditAction;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.KycSummary;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25034springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.delcom.ifs25034springboot.domain.repository.IAuditLogRepository;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Alur bisnis berkas KYC. Tidak mengimpor Vaadin atau Spring. */
public class KycUseCase {
    private final IKycRepository repo;
    private final IAuditLogRepository audit;
    private final KycAnalyzer analyzer;
    private final Clock clock;

    public KycUseCase(IKycRepository repo, IAuditLogRepository audit, KycAnalyzer analyzer, Clock clock) {
        this.repo = repo;
        this.audit = audit;
        this.analyzer = analyzer;
        this.clock = clock;
    }

    /** Berkas milik pengguna sendiri. */
    public List<KycSubmission> list(User viewer, ListQuery query) {
        return apply(repo.findByUserId(viewer.getId()), query);
    }

    /** Admin melihat berkas pengguna lain (read-only). */
    public List<KycSubmission> listOf(User actor, int targetUserId, ListQuery query) {
        requireAdmin(actor);
        return apply(repo.findByUserId(targetUserId), query);
    }

    public KycSubmission get(User viewer, int id) {
        KycSubmission s = repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Berkas tidak ditemukan"));
        if (!s.getUserId().equals(viewer.getId()) && viewer.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Anda tidak berhak melihat berkas ini");
        }
        return s;
    }

    public List<KycSubmission> saveAll(User actor, List<KycSubmission> items) {
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada data untuk disimpan");
        }
        List<Integer> ids = new ArrayList<>();
        for (KycSubmission s : items) {
            s.setUserId(actor.getId());
            KycSubmission saved = repo.save(s);
            ids.add(saved.getId());
            log(actor, saved.getId(), AuditAction.CREATED, null, KycStatus.PENDING.name(), "Pengajuan " + saved.getApplicantName());
        }
        recalculateAll();
        return ids.stream().map(id -> repo.findById(id).orElseThrow()).toList();
    }

    /** Menghitung ulang kluster untuk semua berkas, dan skor hanya untuk berkas yang masih menunggu (yang sudah diputuskan dibekukan). */
    public void recalculateAll() {
        List<KycSubmission> all = repo.findAll();
        ClusterDetector.assign(all);
        for (KycSubmission s : all) {
            if (s.getStatus() == KycStatus.PENDING) {
                analyzer.analyze(s);
                repo.save(s);
            }
        }
    }

    /** Mengubah data berkas milik sendiri yang masih menunggu review. Skor dihitung ulang; narasi memakai penjelasan deterministik. */
    public KycSubmission update(User actor, int id, KycInput input) {
        KycSubmission s = repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Berkas tidak ditemukan"));
        if (!s.getUserId().equals(actor.getId())) {
            throw new ForbiddenException("Hanya pemilik berkas yang dapat mengubah");
        }
        if (s.getStatus() != KycStatus.PENDING) {
            throw new ValidationException("Berkas yang sudah diputuskan tidak dapat diubah");
        }
        analyzer.edit(s, input);
        repo.save(s);
        recalculateAll();
        KycSubmission fresh = repo.findById(id).orElseThrow();
        AiExplanation explanation = FallbackExplainer.explain(PiiMasker.redact(fresh, 0));
        fresh.setNarrative(explanation.narrative());
        fresh.setCallQuestions(new ArrayList<>(explanation.questions()));
        repo.save(fresh);
        log(actor, id, AuditAction.UPDATED, KycStatus.PENDING.name(), KycStatus.PENDING.name(), "Data pengajuan diperbarui");
        return fresh;
    }

    public KycSubmission decide(User actor, int id, KycStatus decision, List<String> considered, String reason,
                                boolean seniorApproved, String overrideReason) {
        if (decision != KycStatus.VERIFIED && decision != KycStatus.REJECTED) {
            throw new ValidationException("Keputusan harus Setujui atau Tolak");
        }
        KycSubmission s = repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Berkas tidak ditemukan"));
        if (!s.getUserId().equals(actor.getId())) {
            throw new ForbiddenException("Hanya pemilik berkas yang dapat memutuskan (Admin bersifat read-only)");
        }
        if (s.getStatus() != KycStatus.PENDING) {
            throw new ValidationException("Berkas ini sudah diputuskan");
        }
        if (considered == null || considered.isEmpty()) {
            throw new ValidationException("Pilih minimal satu faktor yang menjadi pertimbangan utama");
        }
        if (reason == null || reason.trim().length() < 5) {
            throw new ValidationException("Alasan keputusan wajib diisi (minimal 5 karakter)");
        }
        if (decision == KycStatus.VERIFIED && s.getComplianceTier() == ComplianceTier.EDD && !seniorApproved) {
            throw new ValidationException("Jalur EDD memerlukan persetujuan pejabat senior sebelum disetujui");
        }
        boolean override = DecisionPolicy.isOverride(s.getRiskLevel(), s.getComplianceTier(), decision);
        if (override && (overrideReason == null || overrideReason.isBlank())) {
            throw new ValidationException("Keputusan berlawanan dengan rekomendasi sistem: alasan override wajib diisi");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        s.setStatus(decision);
        s.setDecisionReason(reason.trim());
        s.setDecidedAt(now);
        s.setDecisionMemo(DecisionMemo.generate(s, decision, considered, reason.trim(),
                override ? overrideReason.trim() : null, seniorApproved, actor.getName(), now));
        KycSubmission saved = repo.save(s);
        log(actor, id, AuditAction.DECIDED, KycStatus.PENDING.name(), decision.name(),
                reason.trim() + (override ? " | Override: " + overrideReason.trim() : ""));
        return saved;
    }

    public void delete(User actor, int id) {
        KycSubmission s = repo.findById(id).orElseThrow(() -> new EntityNotFoundException("Berkas tidak ditemukan"));
        if (!s.getUserId().equals(actor.getId())) {
            throw new ForbiddenException("Hanya pemilik berkas yang dapat menghapus");
        }
        repo.deleteById(id);
        log(actor, id, AuditAction.DELETED, s.getStatus().name(), null, "Pengajuan " + s.getApplicantName() + " dihapus");
        recalculateAll();
    }

    public List<AuditLog> auditTrail(User viewer, int submissionId) {
        get(viewer, submissionId);
        List<AuditLog> logs = new ArrayList<>(audit.findBySubmissionId(submissionId));
        logs.sort(Comparator.comparing(AuditLog::getCreatedAt));
        return logs;
    }

    public KycSummary summarize(List<KycSubmission> items) {
        int pending = 0;
        int verified = 0;
        int rejected = 0;
        int high = 0;
        int clustered = 0;
        for (KycSubmission s : items) {
            if (s.getStatus() == KycStatus.PENDING) {
                pending++;
            } else if (s.getStatus() == KycStatus.VERIFIED) {
                verified++;
            } else {
                rejected++;
            }
            if (s.getRiskLevel() == RiskLevel.HIGH) {
                high++;
            }
            if (s.getClusterSize() > 1) {
                clustered++;
            }
        }
        return new KycSummary(items.size(), pending, verified, rejected, high, clustered);
    }

    private List<KycSubmission> apply(List<KycSubmission> source, ListQuery q) {
        String text = q.text() == null ? "" : q.text().trim().toLowerCase(Locale.ROOT);
        return source.stream()
                .filter(q.status()::matches)
                .filter(q.risk()::matches)
                .filter(q.tier()::matches)
                .filter(s -> text.isEmpty() || contains(s.getApplicantName(), text) || contains(s.getOccupation(), text)
                        || contains(s.getSector(), text))
                .sorted(q.sort().comparator())
                .toList();
    }

    private static boolean contains(String value, String text) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(text);
    }

    private static void requireAdmin(User actor) {
        if (actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Hanya admin yang dapat melihat berkas pengguna lain");
        }
    }

    private void log(User actor, Integer submissionId, AuditAction action, String from, String to, String reason) {
        AuditLog entry = new AuditLog();
        entry.setSubmissionId(submissionId);
        entry.setActorUserId(actor.getId());
        entry.setActorName(actor.getName());
        entry.setAction(action);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setReason(reason);
        entry.setCreatedAt(LocalDateTime.now(clock));
        audit.save(entry);
    }
}
