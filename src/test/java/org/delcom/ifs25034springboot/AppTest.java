package org.delcom.ifs25034springboot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.vaadin.flow.server.AppShellSettings;

import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Memastikan konteks Spring terangkai (H2 dari application-test.yaml), admin dan data contoh ter-seed, dan main() berjalan. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
class AppTest {
    @Autowired
    private IUserRepository users;
    @Autowired
    private KycAiUseCase aiUseCase;
    @Autowired
    private KycUseCase kycUseCase;

    @Test
    void contextLoadsAndSeedsAdminAndDemoData() {
        assertNotNull(aiUseCase);
        User admin = users.findByUsername("admin").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(kycUseCase.list(admin, ListQuery.defaults()).size() >= 4);
    }

    @Test
    void configurePageAddsMetaDescription() {
        AppShellSettings settings = mock(AppShellSettings.class);
        new App().configurePage(settings);
        verify(settings).addMetaTag(eq("description"), anyString());
    }

    @Test
    void mainStartsApplication() {
        App.main(new String[]{
                "--spring.profiles.active=test",
                "--spring.main.web-application-type=none",
                "--spring.autoconfigure.exclude=com.vaadin.flow.spring.SpringBootAutoConfiguration"
        });
    }
}