package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    private static final Logger LOG = LoggerFactory.getLogger(LoadingIndicatorInitListener.class);
    private static final String STYLES_RESOURCE = "META-INF/resources/styles.css";
    private static final String LUMO_CSS_TOKEN = "lumo.css";
    private static final String REL_ATTR = "rel";
    private static final String HREF_ATTR = "href";
    private static final String ID_ATTR = "id";
    private static final String BOOT_FALLBACK_ID = "boot-fallback";
    private static final String STYLESHEET_REL = "stylesheet";
    private static final String BOOT_CSS =
            "vaadin-connection-indicator{display:none !important;}"
                    + ".boot-fallback{position:fixed;inset:0;z-index:1000;overflow:auto;}"
                    + ".boot-fallback p{line-height:1.5;}";
    private static final String INLINE_STYLES = loadMinifiedStyles() + BOOT_CSS;
    private static final String FALLBACK_SYNC_JS =
            "(function(){var f=null,o=null,s=function(){if(!f){f=document.getElementById('boot-fallback');}"
                    + "var t=document.getElementById('outlet');if(!t||!f){return;}"
                    + "if(t.querySelector('main')){if(f.parentNode){f.parentNode.removeChild(f);}"
                    + "if(o){o.disconnect();o=null;}}};"
                    + "var i=function(){s();var t=document.getElementById('outlet');"
                    + "if(t&&f&&f.parentNode&&typeof MutationObserver!=='undefined'){"
                    + "o=new MutationObserver(s);o.observe(t,{childList:true,subtree:true});}};"
                    + "if(document.readyState==='loading'){document.addEventListener('DOMContentLoaded',i);}"
                    + "else{i();}})();";
    private static final String HIDE_INDICATOR_JS =
            "const ci = document.querySelector('vaadin-connection-indicator');"
                    + "if (ci) { ci.setAttribute('aria-hidden', 'true'); }";

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> enhanceBootstrapDocument(response.getDocument()));
        event.getSource().addUIInitListener(uiEvent -> configureUi(uiEvent.getUI()));
    }

    static void enhanceBootstrapDocument(Document doc) {
        Element html = doc.selectFirst("html");
        if (html != null) {
            html.attr("lang", "id");
        }
        doc.title("Smart E-KYC | Sistem Verifikasi Calon Nasabah");
        if (doc.head().selectFirst("meta[name=theme-color]") == null) {
            doc.head().appendElement("meta").attr("name", "theme-color").attr("content", "#0f2544");
        }
        deferLumoStylesheet(doc);
        injectInlineStyles(doc);
        injectFallbackScript(doc);
        injectBootFallback(doc);
    }

    private static void deferLumoStylesheet(Document doc) {
        for (Element link : doc.head().select("link[rel=stylesheet]")) {
            String href = link.attr(HREF_ATTR);
            if (href.contains(LUMO_CSS_TOKEN)) {
                doc.head().appendElement("noscript")
                        .appendElement("link")
                        .attr(REL_ATTR, STYLESHEET_REL)
                        .attr(HREF_ATTR, href);
                link.attr(REL_ATTR, "preload")
                        .attr("as", "style")
                        .attr("onload", "this.onload=null;this.rel='stylesheet'");
            }
        }
    }

    private static void injectInlineStyles(Document doc) {
        if (doc.getElementById("smartekyc-inline-css") == null) {
            doc.head().appendElement("style")
                    .attr(ID_ATTR, "smartekyc-inline-css")
                    .appendChild(new DataNode(INLINE_STYLES));
        }
    }

    private static void injectFallbackScript(Document doc) {
        if (doc.getElementById("boot-fallback-sync") == null) {
            doc.head().appendElement("script")
                    .attr(ID_ATTR, "boot-fallback-sync")
                    .appendChild(new DataNode(FALLBACK_SYNC_JS));
        }
    }

    private static void injectBootFallback(Document doc) {
        if (doc.getElementById(BOOT_FALLBACK_ID) == null) {
            Element main = doc.body().appendElement("main")
                    .attr(ID_ATTR, BOOT_FALLBACK_ID)
                    .addClass("login-page")
                    .addClass(BOOT_FALLBACK_ID);
            Element card = main.appendElement("div").addClass("login-card");
            card.appendElement("div").addClass("login-header-badge")
                    .text("Portal Internal Bank • KYC & Kepatuhan");
            card.appendElement("h1").text("Sistem Verifikasi Calon Nasabah");
            card.appendElement("p").text(
                    "Portal internal verifikasi identitas calon nasabah (Smart E-KYC), "
                            + "penilaian risiko otomatis, dan audit kepatuhan perbankan."
            );
        }
    }

    private static String loadMinifiedStyles() {
        ClassLoader cl = LoadingIndicatorInitListener.class.getClassLoader();
        try (InputStream in = cl.getResourceAsStream(STYLES_RESOURCE)) {
            if (in == null) {
                LOG.warn("Resource {} tidak ditemukan untuk inline CSS", STYLES_RESOURCE);
                return "";
            }
            String raw = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return minifyCss(raw);
        } catch (IOException e) {
            LOG.warn("Gagal membaca {} untuk inline CSS: {}", STYLES_RESOURCE, e.getMessage());
            return "";
        }
    }

    static String minifyCss(String raw) {
        String withoutComments = stripCssComments(raw);
        StringBuilder out = new StringBuilder(withoutComments.length());
        int start = 0;
        int len = withoutComments.length();
        while (start < len) {
            int nl = withoutComments.indexOf('\n', start);
            int end = nl < 0 ? len : nl;
            String line = withoutComments.substring(start, end).trim();
            if (!line.isEmpty()) {
                if (!out.isEmpty()) {
                    out.append(' ');
                }
                out.append(line);
            }
            start = end + 1;
        }
        return out.toString();
    }

    private static String stripCssComments(String raw) {
        StringBuilder out = new StringBuilder(raw.length());
        int i = 0;
        int len = raw.length();
        while (i < len) {
            int open = raw.indexOf("/*", i);
            if (open < 0) {
                out.append(raw, i, len);
                break;
            }
            out.append(raw, i, open);
            int close = raw.indexOf("*/", open + 2);
            if (close < 0) {
                break;
            }
            i = close + 2;
        }
        return out.toString();
    }

    static void configureUi(UI ui) {
        var config = ui.getLoadingIndicatorConfiguration();
        config.setFirstDelay(150);
        config.setSecondDelay(1500);
        config.setThirdDelay(5000);
        ui.getPage().executeJs(HIDE_INDICATOR_JS);
    }
}
