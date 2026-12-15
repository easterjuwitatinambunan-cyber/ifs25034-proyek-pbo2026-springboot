package org.delcom.ifs25034springboot;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.server.PWA;
import com.vaadin.flow.shared.communication.PushMode;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Smart E-KYC: verifikasi calon nasabah dengan skor risiko transparan, deteksi kluster, dan jalur SDD/EDD. */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
@PWA(name = "Smart E-KYC", shortName = "SmartKYC")
@Push(value = PushMode.MANUAL)
public class App implements AppShellConfigurator {
    public static void main(String[] args) {
        DotEnv.load();
        SpringApplication.run(App.class, args);
    }

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addMetaTag(
                "description",
                "Portal Internal Sistem Verifikasi Calon Nasabah (Smart E-KYC) dan Kepatuhan Perbankan berbasis Spring Boot dan Vaadin 25."
        );
    }
}
