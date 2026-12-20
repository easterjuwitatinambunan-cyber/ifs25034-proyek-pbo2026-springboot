package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/**
 * Mengatur indikator loading global dan menyisipkan shell semantik awal (main + h1) pada HTML bootstrap.
 *
 * <p>Shell diletakkan di {@code <body>} (di LUAR {@code #outlet}) karena router klien Vaadin mengosongkan
 * {@code #outlet} begitu navigasi dimulai, sedangkan tampilan Flow baru tiba setelah round-trip ke server.
 * Pada jeda itu halaman tidak punya landmark {@code main} maupun heading level-1 (pelanggaran Axe
 * {@code landmark-one-main} dan {@code page-has-heading-one}). Skrip kecil menghapus shell begitu tampilan
 * Flow yang memuat {@code <main>} sudah terpasang, sehingga setelah hidrasi hanya ada satu landmark main.</p>
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    private static final String BOOT_CSS =
            "vaadin-connection-indicator { display: none !important; }"
                    + "#boot-shell { position: absolute; top: 0; left: 0; right: 0; box-sizing: border-box; max-width: 560px; margin: 4rem auto; padding: 1.5rem; font-family: system-ui, sans-serif; color: #0f2544; }"
                    + "#boot-shell h1 { font-size: 1.35rem; margin: 0 0 0.5rem 0; }";

    static final String SHELL_ID = "boot-shell";
    static final String CLEANUP_SCRIPT_ID = "boot-shell-cleanup";

    /** Hapus shell setelah ada elemen main lain (milik tampilan Flow) di dokumen. */
    private static final String CLEANUP_JS =
            "(function(){var s=document.getElementById('boot-shell');if(!s){return;}"
                    + "var check=function(){if(document.querySelector('main:not(#boot-shell)')){s.remove();return true;}return false;};"
                    + "if(check()){return;}"
                    + "var o=new MutationObserver(function(){if(check()){o.disconnect();}});"
                    + "o.observe(document.body,{childList:true,subtree:true});})();";

    private static final String HIDE_INDICATOR_JS =
            "const ci = document.querySelector('vaadin-connection-indicator'); if (ci) { ci.setAttribute('aria-hidden', 'true'); }";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> enhanceBootstrapDocument(response.getDocument()));
        event.getSource().addUIInitListener(uiEvent -> configureUi(uiEvent.getUI()));
    }

    static void enhanceBootstrapDocument(Document doc) {
        doc.title("Smart E-KYC | Sistem Verifikasi Calon Nasabah");
        doc.head().appendElement("style").text(BOOT_CSS);
        if (doc.getElementById(SHELL_ID) != null) {
            return;
        }
        Element body = doc.body();
        Element shell = new Element("main").attr("id", SHELL_ID);
        shell.appendElement("h1").text("Smart E-KYC — Sistem Verifikasi Calon Nasabah");
        shell.appendElement("p").text("Memuat portal verifikasi calon nasabah...");
        body.prependChild(shell);
        Element cleanup = new Element("script").attr("id", CLEANUP_SCRIPT_ID);
        cleanup.appendChild(new DataNode(CLEANUP_JS));
        shell.after(cleanup);
    }

    static void configureUi(UI ui) {
        var config = ui.getLoadingIndicatorConfiguration();
        config.setFirstDelay(150);
        config.setSecondDelay(1500);
        config.setThirdDelay(5000);
        ui.getPage().executeJs(HIDE_INDICATOR_JS);
    }
}
