package org.delcom.ifs25034springboot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.http.HttpClient;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.delcom.ifs25034springboot.adapter.ai.JdkHttpSender;
import org.delcom.ifs25034springboot.adapter.ai.MiniJson;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryAuditLogRepository;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryKycRepository;
import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.DecisionMemo;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.entity.RiskLevelFilter;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.entity.SortOption;
import org.delcom.ifs25034springboot.domain.entity.StatusFilter;
import org.delcom.ifs25034springboot.domain.entity.TierFilter;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Jacoco100CoverageTest {

    @Test
    void decisionMemoAndAllFilterPredicates() {
        KycSubmission s = new KycSubmission();
        s.setId(77);
        s.setApplicantName("Test Nasabah");
        s.setNikMasked("1271********0001");
        s.setSegment(Segment.UMKM_QRIS);
        s.setRiskScore(10);
        s.setRiskLevel(RiskLevel.LOW);
        s.setComplianceTier(ComplianceTier.SDD);
        s.setClusterSize(1);
        s.setRecommendedLimit(25_000_000L);
        s.setRiskFactors(List.of(new RiskFactor("MITIGASI", "Faktor Mitigasi", -5, "Dokumen lengkap")));
        s.setExtraDocuments(List.of("KTP"));

        String memo = DecisionMemo.generate(s, KycStatus.VERIFIED, List.of("Identitas valid"),
                "Sesuai ketentuan", null, false, "Petugas", TestData.NOW);
        assertTrue(memo.contains("[-5] Faktor Mitigasi"));

        KycSubmission pendingSddLow = new KycSubmission();
        pendingSddLow.setStatus(KycStatus.PENDING);
        pendingSddLow.setComplianceTier(ComplianceTier.SDD);
        pendingSddLow.setRiskLevel(RiskLevel.LOW);

        KycSubmission rejectedCddMed = new KycSubmission();
        rejectedCddMed.setStatus(KycStatus.REJECTED);
        rejectedCddMed.setComplianceTier(ComplianceTier.CDD);
        rejectedCddMed.setRiskLevel(RiskLevel.MEDIUM);

        KycSubmission verifiedEddHigh = new KycSubmission();
        verifiedEddHigh.setStatus(KycStatus.VERIFIED);
        verifiedEddHigh.setComplianceTier(ComplianceTier.EDD);
        verifiedEddHigh.setRiskLevel(RiskLevel.HIGH);

        assertTrue(StatusFilter.REJECTED.matches(rejectedCddMed));
        assertFalse(StatusFilter.REJECTED.matches(pendingSddLow));

        assertTrue(TierFilter.SDD.matches(pendingSddLow));
        assertFalse(TierFilter.SDD.matches(rejectedCddMed));
        assertTrue(TierFilter.CDD.matches(rejectedCddMed));
        assertFalse(TierFilter.CDD.matches(pendingSddLow));
        assertTrue(TierFilter.EDD.matches(verifiedEddHigh));
        assertFalse(TierFilter.EDD.matches(pendingSddLow));

        assertTrue(RiskLevelFilter.MEDIUM.matches(rejectedCddMed));
        assertFalse(RiskLevelFilter.MEDIUM.matches(pendingSddLow));
        assertTrue(RiskLevelFilter.LOW.matches(pendingSddLow));
        assertFalse(RiskLevelFilter.LOW.matches(verifiedEddHigh));
    }

    @Test
    void fileStorageAllImageFormatsAndIoFailures(@TempDir Path tempDir) throws IOException {
        Path fileInsteadOfDir = tempDir.resolve("not-a-dir.txt");
        Files.writeString(fileInsteadOfDir, "blokir direktori");
        assertThrows(DomainException.class, () -> new FileStorage(fileInsteadOfDir));

        FileStorage storage = new FileStorage(tempDir.resolve("uploads"));

        byte[] validJpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
        assertTrue(storage.store("ktp.jpeg", validJpeg).endsWith(".jpeg"));

        byte[] validWebp = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 0};
        assertTrue(storage.store("toko.webp", validWebp).endsWith(".webp"));

        assertThrows(ValidationException.class, () -> storage.store("one.png", new byte[]{0x01}));
        assertThrows(ValidationException.class, () -> storage.store("short.png", new byte[]{(byte) 0x89, 'P', 'N'}));
        assertThrows(ValidationException.class, () -> storage.store("short.jpg", new byte[]{(byte) 0xFF, (byte) 0xD8}));
        assertThrows(ValidationException.class, () -> storage.store("short.webp", new byte[]{'R', 'I', 'F', 'F'}));

        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[]{(byte) 0x89, 'X', 'N', 'G'}));
        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[]{(byte) 0x89, 'P', 'X', 'G'}));
        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[]{(byte) 0x89, 'P', 'N', 'X'}));

        assertThrows(ValidationException.class, () -> storage.store("a.jpg", new byte[]{(byte) 0xFF, 0x00, (byte) 0xFF}));
        assertThrows(ValidationException.class, () -> storage.store("a.jpg", new byte[]{(byte) 0xFF, (byte) 0xD8, 0x00}));

        // Baris 65: d.length >= 12 tetapi d[0] != 'R', serta setiap posisi magic bytes WEBP
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'X', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'X', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'X', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'F', 'X', 0, 0, 0, 0, 'W', 'E', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'X', 'E', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'X', 'B', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'X', 'P'}));
        assertThrows(ValidationException.class, () -> storage.store("a.webp", new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'X'}));

        FileStorage brokenStorage = new FileStorage(tempDir.resolve("empty-uploads"));
        Files.delete(brokenStorage.root());
        assertThrows(DomainException.class, () -> brokenStorage.store("fail.jpeg", validJpeg));
    }

    @Test
    @SuppressWarnings("unchecked")
    void miniJsonScientificUppercaseAndJdkHttpSenderBranches() throws Exception {
        Map<String, Object> multi = new LinkedHashMap<>();
        multi.put("first", 1);
        multi.put("ctrl", "a\u0001b");
        assertEquals("{\"first\":1,\"ctrl\":\"a\\u0001b\"}", MiniJson.write(multi));

        // Baris 173 MiniJson: token.contains("E")
        assertEquals(1000.0, MiniJson.parse("1E3"));
        assertThrows(DomainException.class, () -> MiniJson.parse("   "));
        assertThrows(DomainException.class, () -> MiniJson.parse("{\"a\""));

        // 1. Cabang IOException (port tertutup)
        JdkHttpSender sender = new JdkHttpSender(Duration.ofSeconds(5));
        assertThrows(DomainException.class, () -> sender.post("http://127.0.0.1:1/unreachable", "tok", "{}"));

        // 2. Cabang statusCode < 200 pada JdkHttpSender (baris 30)
        HttpClient mockClient = mock(HttpClient.class);
        HttpResponse<Object> response102 = mock(HttpResponse.class);
        when(response102.statusCode()).thenReturn(102);
        when(mockClient.send(any(), any())).thenReturn(response102);

        Field clientField = JdkHttpSender.class.getDeclaredField("client");
        clientField.setAccessible(true);
        clientField.set(sender, mockClient);

        assertThrows(DomainException.class, () -> sender.post("http://localhost:8080/ai", "tok", "{}"));

        // 3. Cabang InterruptedException pada JdkHttpSender
        when(mockClient.send(any(), any())).thenThrow(new InterruptedException("simulated interrupt"));
        try {
            assertThrows(DomainException.class, () -> sender.post("http://localhost:8080/ai", "tok", "{}"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void kycUseCaseSearchHandlesNullFields() {
        InMemoryKycRepository repo = new InMemoryKycRepository();
        InMemoryAuditLogRepository audit = new InMemoryAuditLogRepository();
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
        KycUseCase useCase = new KycUseCase(repo, audit, TestData.ANALYZER, clock);

        User user = new User();
        user.setId(1);
        user.setUsername("staf");
        user.setName("Staf");
        user.setRole(Role.USER);

        KycSubmission sub = new KycSubmission();
        sub.setUserId(1);
        sub.setApplicantName("Nama Tidak Cocok");
        sub.setOccupation(null);
        sub.setSector(null);
        sub.setStatus(KycStatus.PENDING);
        sub.setRiskLevel(RiskLevel.LOW);
        sub.setComplianceTier(ComplianceTier.SDD);
        sub.setCreatedAt(TestData.NOW);
        repo.save(sub);

        ListQuery query = new ListQuery(SortOption.NEWEST_FIRST, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "katakunci");
        assertFalse(useCase.list(user, query).iterator().hasNext());
    }
}