package org.delcom.ifs25034springboot.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.domain.entity.AuditAction;
import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.util.List;
import java.util.UUID;

/** Tes repository JDBC memakai H2 dalam mode PostgreSQL (tanpa server database). */
class JdbcRepositoriesTest {
    private JdbcUserRepository users;
    private JdbcKycRepository kyc;
    private JdbcAuditLogRepository audit;

    @BeforeEach
    void setUp() {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "");
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        SchemaInitializer schema = new SchemaInitializer(jdbc);
        schema.init();
        schema.init();
        users = new JdbcUserRepository(jdbc);
        kyc = new JdbcKycRepository(jdbc);
        audit = new JdbcAuditLogRepository(jdbc);
    }

    private User newUser(String username) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash("hash");
        u.setName("Nama " + username);
        u.setRole(Role.USER);
        return users.save(u);
    }

    @Test
    void userCrud() {
        User a = newUser("andi");
        assertNotNull(a.getId());
        assertEquals("andi", users.findById(a.getId()).orElseThrow().getUsername());
        assertEquals(a.getId(), users.findByUsername("andi").orElseThrow().getId());
        assertTrue(users.findByUsername("tidak-ada").isEmpty());
        assertTrue(users.findById(999).isEmpty());
        a.setName("Nama Baru");
        a.setRole(Role.ADMIN);
        a.setPhotoPath("/uploads/x.png");
        users.save(a);
        User reloaded = users.findById(a.getId()).orElseThrow();
        assertEquals("Nama Baru", reloaded.getName());
        assertEquals(Role.ADMIN, reloaded.getRole());
        assertEquals("/uploads/x.png", reloaded.getPhotoPath());
        newUser("budi");
        assertEquals(2, users.findAll().size());
        assertTrue(users.deleteById(a.getId()));
        assertFalse(users.deleteById(a.getId()));
    }

    @Test
    void updatingMissingRowFails() {
        User ghost = new User();
        ghost.setId(12345);
        ghost.setUsername("hantu");
        ghost.setPasswordHash("h");
        ghost.setName("Hantu");
        assertThrows(EntityNotFoundException.class, () -> users.save(ghost));
    }

    @Test
    void kycRoundTrip() {
        User owner = newUser("petugas");
        TestData.In in = TestData.in();
        in.pattern = MutationPattern.RAPID_SMALL_DEPOSITS;
        in.mutation = 70_000_000;
        in.address = false;
        in.docPath = "/uploads/ktp.png";
        KycSubmission s = TestData.analyzed(in);
        s.setUserId(owner.getId());
        s.setNarrative("Narasi \"berkutip\"\nbaris kedua");
        s.setCallQuestions(List.of("Q1?", "Q2?", "Q3?"));
        KycSubmission saved = kyc.save(s);
        assertNotNull(saved.getId());

        KycSubmission loaded = kyc.findById(saved.getId()).orElseThrow();
        assertEquals(s.getApplicantName(), loaded.getApplicantName());
        assertEquals("3201********0001", loaded.getNikMasked());
        assertEquals(s.getPhoneHash(), loaded.getPhoneHash());
        assertEquals(s.getRiskScore(), loaded.getRiskScore());
        assertEquals(s.getRiskLevel(), loaded.getRiskLevel());
        assertEquals(s.getRiskFactors().size(), loaded.getRiskFactors().size());
        assertEquals(s.getRiskFactors().get(0).label(), loaded.getRiskFactors().get(0).label());
        assertEquals(s.getComplianceTier(), loaded.getComplianceTier());
        assertEquals(s.getExtraDocuments(), loaded.getExtraDocuments());
        assertEquals(s.getRecommendedLimit(), loaded.getRecommendedLimit());
        assertEquals("Narasi \"berkutip\"\nbaris kedua", loaded.getNarrative());
        assertEquals(List.of("Q1?", "Q2?", "Q3?"), loaded.getCallQuestions());
        assertEquals(MutationPattern.RAPID_SMALL_DEPOSITS, loaded.getMutationPattern());
        assertFalse(loaded.isAddressVerifiable());
        assertEquals("/uploads/ktp.png", loaded.getDocPath());
        assertNull(loaded.getClusterId());
        assertNull(loaded.getDecidedAt());
        assertEquals(KycStatus.PENDING, loaded.getStatus());
        assertEquals(TestData.NOW, loaded.getCreatedAt());

        loaded.setClusterId(4);
        loaded.setClusterSize(3);
        loaded.setStatus(KycStatus.REJECTED);
        loaded.setDecisionReason("Ditolak");
        loaded.setDecisionMemo("Memo");
        loaded.setDecidedAt(TestData.NOW.plusHours(1));
        kyc.save(loaded);
        KycSubmission again = kyc.findById(saved.getId()).orElseThrow();
        assertEquals(4, again.getClusterId());
        assertEquals(3, again.getClusterSize());
        assertEquals(KycStatus.REJECTED, again.getStatus());
        assertEquals("Memo", again.getDecisionMemo());
        assertEquals(TestData.NOW.plusHours(1), again.getDecidedAt());

        assertEquals(1, kyc.findByUserId(owner.getId()).size());
        assertEquals(0, kyc.findByUserId(owner.getId() + 100).size());
        assertEquals(1, kyc.findAll().size());
        assertTrue(kyc.deleteById(saved.getId()));
        assertTrue(kyc.findAll().isEmpty());
    }

    @Test
    void auditLogs() {
        User actor = newUser("petugas");

        AuditLog a = new AuditLog();
        a.setSubmissionId(5);
        a.setActorUserId(actor.getId());
        a.setActorName(actor.getName());
        a.setAction(AuditAction.DECIDED);
        a.setFromStatus("PENDING");
        a.setToStatus("VERIFIED");
        a.setReason("Lengkap");
        a.setCreatedAt(TestData.NOW);
        audit.save(a);

        AuditLog b = new AuditLog();
        b.setSubmissionId(6);
        b.setActorUserId(actor.getId());
        b.setActorName(actor.getName());
        b.setAction(AuditAction.CREATED);
        b.setCreatedAt(TestData.NOW);
        audit.save(b);

        List<AuditLog> logs = audit.findBySubmissionId(5);
        assertEquals(1, logs.size());
        assertEquals(AuditAction.DECIDED, logs.get(0).getAction());
        assertEquals("Lengkap", logs.get(0).getReason());
        assertEquals(TestData.NOW, logs.get(0).getCreatedAt());
        assertNull(audit.findBySubmissionId(6).get(0).getFromStatus());
        assertEquals(2, audit.findAll().size());
    }
}