package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

/**
 * Mengatur indikator loading global dan menyisipkan shell semantik awal (title, main, h1) pada HTML bootstrap
 * agar audit aksesibilitas lolos baik sebelum maupun sesudah hidrasi Vaadin.
 */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    private static final String BOOT_CSS =
            "vaadin-connection-indicator { display: none !important; }"
                    + ".boot-shell { max-width: 560px; margin: 4rem auto; padding: 1.5rem; font-family: system-ui, sans-serif; color: #0f2544; }"
                    + ".boot-shell h1 { font-size: 1.35rem; margin: 0 0 0.5rem 0; }";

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
        Element outlet = doc.getElementById("outlet");
        if (outlet != null && outlet.children().isEmpty()) {
            Element main = outlet.appendElement("main").addClass("boot-shell");
            main.appendElement("h1").text("Smart E-KYC — Sistem Verifikasi Calon Nasabah");
            main.appendElement("p").text("Memuat portal verifikasi calon nasabah...");
        }
    }

    static void configureUi(UI ui) {
        var config = ui.getLoadingIndicatorConfiguration();
        config.setFirstDelay(150);
        config.setSecondDelay(1500);
        config.setThirdDelay(5000);
        ui.getPage().executeJs(HIDE_INDICATOR_JS);
    }
}
