package org.delcom.ifs25034springboot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class DotEnvTest {

    @Test
    void loadsKeysAndIgnoresNoise() throws Exception {
        Path dir = Files.createTempDirectory("dotenv");
        Path file = dir.resolve(".env");
        Files.write(file, List.of("# komentar", "", "tanpa-sama-dengan", "=kosong-kunci", "SMARTEKYC_T1=nilai",
                "SMARTEKYC_T2 = \"dengan spasi\" ", "SMARTEKYC_T3='kutip tunggal'", "SMARTEKYC_T4=\"tidak-seimbang'",
                "SMARTEKYC_T5=\"", "SMARTEKYC_T6=", "PATH=tidak-boleh-menimpa"));
        System.setProperty("SMARTEKYC_T7", "sudah-ada");
        DotEnv.load(file);
        DotEnv.apply("SMARTEKYC_T7=baru");
        assertEquals("nilai", System.getProperty("SMARTEKYC_T1"));
        assertEquals("dengan spasi", System.getProperty("SMARTEKYC_T2"));
        assertEquals("kutip tunggal", System.getProperty("SMARTEKYC_T3"));
        assertEquals("\"tidak-seimbang'", System.getProperty("SMARTEKYC_T4"));
        assertEquals("\"", System.getProperty("SMARTEKYC_T5"));
        assertEquals("", System.getProperty("SMARTEKYC_T6"));
        assertEquals("sudah-ada", System.getProperty("SMARTEKYC_T7"));
        assertNull(System.getProperty("tanpa-sama-dengan"));
        Files.delete(file);
        Files.delete(dir);
    }

    @Test
    void missingFileIsNoOpAndDirectoryFails() throws Exception {
        DotEnv.load(Path.of("tidak-ada-berkas.env"));
        DotEnv.load();
        Path dir = Files.createTempDirectory("dotenv");
        assertThrows(UncheckedIOException.class, () -> DotEnv.load(dir));
        Files.delete(dir);
    }
}
