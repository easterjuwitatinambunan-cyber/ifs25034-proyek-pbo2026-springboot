package org.delcom.ifs25034springboot.framework.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.Test;

/** Shell semantik (main + h1) harus ada di body, di luar #outlet, dan tidak ditambahkan dua kali. */
class LoadingIndicatorInitListenerTest {
    private static Document bootstrapDocument() {
        return Jsoup.parse("<html lang=\"id\"><head></head><body><div id=\"outlet\"></div></body></html>");
    }

    @Test
    void shellHasMainAndH1OutsideOutlet() {
        Document doc = bootstrapDocument();
        LoadingIndicatorInitListener.enhanceBootstrapDocument(doc);

        Element shell = doc.getElementById(LoadingIndicatorInitListener.SHELL_ID);
        assertNotNull(shell);
        assertEquals("main", shell.tagName());
        assertEquals(1, shell.select("h1").size());
        assertSame(shell, doc.body().child(0));
        assertEquals(0, doc.select("#outlet main").size());
        assertEquals(1, doc.select("script#" + LoadingIndicatorInitListener.CLEANUP_SCRIPT_ID).size());
        assertEquals("Smart E-KYC | Sistem Verifikasi Calon Nasabah", doc.title());
    }

    @Test
    void shellIsNotDuplicated() {
        Document doc = bootstrapDocument();
        LoadingIndicatorInitListener.enhanceBootstrapDocument(doc);
        LoadingIndicatorInitListener.enhanceBootstrapDocument(doc);

        assertEquals(1, doc.select("main#" + LoadingIndicatorInitListener.SHELL_ID).size());
    }
}
