package org.delcom.ifs25034springboot.adapter.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.adapter.presenter.KycPresenter;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.delcom.ifs25034springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

class PresenterAndStorageTest {

    @Test
    void presenterFormatting() {
        assertEquals("Rp 1,000,000.00", KycPresenter.money(1_000_000));
        assertEquals("Rp 500,000.00 / hari (Tier Mikro)", KycPresenter.limit(500_000));
        KycSubmission s = new KycSubmission();
        s.setRiskScore(86);
        assertEquals("86 / 100", KycPresenter.score(s));
        assertEquals("Tidak ada kluster", KycPresenter.clusterLabel(s));
        s.setClusterSize(3);
        assertEquals("Kluster baru (3 pengajuan)", KycPresenter.clusterLabel(s));
        s.setClusterId(0);
        assertEquals("Kluster baru (3 pengajuan)", KycPresenter.clusterLabel(s));
        s.setClusterId(7);
        assertEquals("Kluster #7 (3 pengajuan)", KycPresenter.clusterLabel(s));
        assertEquals("+30  Rasio", KycPresenter.factorLine(new RiskFactor("A", "Rasio", 30, "e")));
        assertEquals("-10  Bukti", KycPresenter.factorLine(new RiskFactor("B", "Bukti", -10, "e")));
        assertEquals("badge-high", KycPresenter.riskCssClass(RiskLevel.HIGH));
        assertEquals("badge-medium", KycPresenter.riskCssClass(RiskLevel.MEDIUM));
        assertEquals("badge-low", KycPresenter.riskCssClass(RiskLevel.LOW));
    }

    @Test
    void presenterParsing() {
        assertEquals(5_000_000, KycPresenter.parseMoney("Omzet", "Rp 5.000.000"));
        assertEquals(5_000_000, KycPresenter.parseMoney("Omzet", "5,000,000"));
        assertThrows(ValidationException.class, () -> KycPresenter.parseMoney("Omzet", "abc"));
        assertThrows(ValidationException.class, () -> KycPresenter.parseMoney("Omzet", null));
        assertThrows(ValidationException.class, () -> KycPresenter.parseMoney("Omzet", "1234567890123456"));
        assertEquals(0, KycPresenter.parseMoneyOrZero("Omzet", null));
        assertEquals(0, KycPresenter.parseMoneyOrZero("Omzet", "  "));
        assertEquals(12, KycPresenter.parseMoneyOrZero("Omzet", "12"));
    }

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    private static void deleteTree(Path dir) throws Exception {
        try (var walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    @Test
    void storesValidImages() throws Exception {
        Path dir = Files.createTempDirectory("kyc-upload");
        try {
            FileStorage storage = new FileStorage(dir.resolve("sub"));
            assertTrue(Files.isDirectory(storage.root()));
            String png = storage.store("KTP.PNG", PNG);
            assertTrue(png.startsWith("/uploads/") && png.endsWith(".png"));
            assertTrue(Files.exists(storage.root().resolve(png.substring("/uploads/".length()))));
            assertTrue(storage.store("a.jpg", JPG).endsWith(".jpg"));
            assertTrue(storage.store("a.jpeg", JPG).endsWith(".jpeg"));
            assertTrue(storage.store("a.webp", WEBP).endsWith(".webp"));
        } finally {
            deleteTree(dir);
        }
    }

    @Test
    void rejectsInvalidUploads() throws Exception {
        Path dir = Files.createTempDirectory("kyc-upload");
        try {
            FileStorage storage = new FileStorage(dir);
            assertThrows(ValidationException.class, () -> storage.store("a.png", null));
            assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[0]));
            assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[2 * 1024 * 1024 + 1]));
            assertThrows(ValidationException.class, () -> storage.store("a.gif", PNG));
            assertThrows(ValidationException.class, () -> storage.store(null, PNG));
            assertThrows(ValidationException.class, () -> storage.store("noext", PNG));
            assertThrows(ValidationException.class, () -> storage.store("a.png", "<html>".getBytes()));
            assertFalse(FileStorage.looksLikeImage(new byte[]{1, 2}));
            assertFalse(FileStorage.looksLikeImage(new byte[]{(byte) 0xFF, (byte) 0xD8}));
            assertFalse(FileStorage.looksLikeImage(new byte[]{'R', 'I', 'F', 'F'}));
            assertFalse(FileStorage.looksLikeImage(new byte[]{(byte) 0x89, 'P', 'N', 'X'}));
            assertEquals("png", FileStorage.extension("a.b.PNG"));
        } finally {
            deleteTree(dir);
        }
    }

    @Test
    void reportsIoFailures() throws Exception {
        Path dir = Files.createTempDirectory("kyc-upload");
        try {
            Path asFile = dir.resolve("bukan-folder");
            Files.writeString(asFile, "x");
            assertThrows(DomainException.class, () -> new FileStorage(asFile));

            Path root = dir.resolve("root");
            FileStorage storage = new FileStorage(root);
            deleteTree(root);
            Files.writeString(root, "sekarang berkas");
            assertThrows(DomainException.class, () -> storage.store("a.png", PNG));
        } finally {
            deleteTree(dir);
        }
    }
}
