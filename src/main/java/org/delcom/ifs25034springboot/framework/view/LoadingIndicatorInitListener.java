package org.delcom.ifs25034springboot.framework.view;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/** Indikator loading global: muncul cepat saat server memproses aksi (mis. menunggu AI). */
@Component
public class LoadingIndicatorInitListener implements VaadinServiceInitListener {
    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(uiEvent -> {
            var ui = uiEvent.getUI();
            var config = ui.getLoadingIndicatorConfiguration();
            config.setFirstDelay(150);
            config.setSecondDelay(1500);
            config.setThirdDelay(5000);
            ui.getPage().executeJs(
                    "const ci = document.querySelector('vaadin-connection-indicator'); if (ci) { ci.setAttribute('aria-hidden', 'true'); }"
            );
        });
    }
}
