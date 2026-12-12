package org.delcom.ifs25034springboot.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.adapter.ai.HttpSender;
import org.delcom.ifs25034springboot.adapter.ai.InMemoryKycAiService;
import org.delcom.ifs25034springboot.adapter.ai.OpenAiKycService;
import org.delcom.ifs25034springboot.adapter.repository.SchemaInitializer;
import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.ComplianceRuleEngine;
import org.delcom.ifs25034springboot.domain.AuthToken;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.PiiHasher;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.repository.IAuditLogRepository;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import java.nio.file.Files;
import java.time.Clock;
import java.util.UUID;

class AppConfigTest {

    @Test
    void wiresAllBeans() throws Exception {
        AppConfig cfg = new AppConfig();
        JdbcTemplate jdbc = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", ""));
        SchemaInitializer schema = cfg.schemaInitializer(jdbc);
        schema.init();
        IUserRepository users = cfg.userRepository(jdbc, schema);
        IKycRepository kycRepo = cfg.kycRepository(jdbc, schema);
        IAuditLogRepository auditRepo = cfg.auditLogRepository(jdbc, schema);
        Clock clock = cfg.clock();
        ComplianceRuleEngine engine = cfg.complianceRuleEngine();
        PiiHasher hasher = cfg.piiHasher("");
        AuthToken tokens = cfg.authToken(null);
        KycAnalyzer analyzer = cfg.kycAnalyzer(engine, hasher);
        assertNotNull(tokens);
        FileStorage storage = cfg.fileStorage(Files.createTempDirectory("cfg-upload").toString());
        HttpSender sender = cfg.httpSender();
        assertNotNull(storage.root());
        assertNotNull(sender);
        assertNotNull(clock);

        AuthUseCase auth = cfg.authUseCase(users);
        UserUseCase userUseCase = cfg.userUseCase(users);
        KycUseCase kyc = cfg.kycUseCase(kycRepo, auditRepo, analyzer, clock);
        KycAiUseCase ai = cfg.kycAiUseCase(cfg.kycAiService(sender, "", "", "m"), kycRepo, analyzer, clock);
        assertNotNull(userUseCase);
        assertNotNull(kyc);
        assertNotNull(ai);

        var runner = cfg.seeder(auth, kyc, kycRepo, analyzer, clock, "root", "rootpw", true);
        runner.run(null);
        runner.run(null);
        assertEquals(1, users.findAll().size());
        User admin = users.findByUsername("root").orElseThrow();
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(4, kyc.list(admin, ListQuery.defaults()).size());

        AppConfig other = new AppConfig();
        var noDemo = other.seeder(auth, kyc, kycRepo, analyzer, clock, "root2", "rootpw2", false);
        noDemo.run(null);
        assertEquals(0, kyc.list(users.findByUsername("root2").orElseThrow(), ListQuery.defaults()).size());
    }

    @Test
    void secretsFallBackOnlyWhenBlank() {
        assertEquals(AppConfig.DEV_FALLBACK, AppConfig.orFallback(null));
        assertEquals(AppConfig.DEV_FALLBACK, AppConfig.orFallback("  "));
        assertEquals("nilai-asli", AppConfig.orFallback(" nilai-asli "));
    }

    @Test
    void choosesAiImplementation() {
        AppConfig cfg = new AppConfig();
        HttpSender sender = (u, t, b) -> "";
        assertTrue(cfg.kycAiService(sender, "", "", "m") instanceof InMemoryKycAiService);
        assertTrue(cfg.kycAiService(sender, "https://x", "key", "m") instanceof InMemoryKycAiService);
        assertTrue(cfg.kycAiService(sender, " https://x/v1 ", " rahasia ", "m") instanceof OpenAiKycService);
    }

    @Test
    void aiConfiguredRules() {
        assertFalse(AppConfig.aiConfigured(null, "k1"));
        assertFalse(AppConfig.aiConfigured("  ", "k1"));
        assertFalse(AppConfig.aiConfigured("https://x", null));
        assertFalse(AppConfig.aiConfigured("https://x", " "));
        assertFalse(AppConfig.aiConfigured("https://x", " key "));
        assertTrue(AppConfig.aiConfigured("https://x", "k1"));
    }
}
