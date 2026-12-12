package org.delcom.ifs25034springboot.config;

import org.delcom.ifs25034springboot.adapter.ai.HttpSender;
import org.delcom.ifs25034springboot.adapter.ai.InMemoryKycAiService;
import org.delcom.ifs25034springboot.adapter.ai.JdkHttpSender;
import org.delcom.ifs25034springboot.adapter.ai.OpenAiKycService;
import org.delcom.ifs25034springboot.adapter.repository.JdbcAuditLogRepository;
import org.delcom.ifs25034springboot.adapter.repository.JdbcKycRepository;
import org.delcom.ifs25034springboot.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25034springboot.adapter.repository.SchemaInitializer;
import org.delcom.ifs25034springboot.adapter.storage.FileStorage;
import org.delcom.ifs25034springboot.domain.ComplianceRuleEngine;
import org.delcom.ifs25034springboot.domain.AuthToken;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.PiiHasher;
import org.delcom.ifs25034springboot.domain.entity.ListQuery;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.repository.IAuditLogRepository;
import org.delcom.ifs25034springboot.domain.repository.IKycAiService;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import org.delcom.ifs25034springboot.domain.repository.IUserRepository;
import org.delcom.ifs25034springboot.usecase.AuthUseCase;
import org.delcom.ifs25034springboot.usecase.KycAiUseCase;
import org.delcom.ifs25034springboot.usecase.KycUseCase;
import org.delcom.ifs25034springboot.usecase.UserUseCase;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** Composition root: merangkai port dan adapter (JDBC, AI, storage) ke use case. */
@Configuration
public class AppConfig {
    /** Nilai cadangan agar aplikasi tetap jalan saat PII_PEPPER / SESSION_SECRET belum diisi. WAJIB diisi di .env produksi. */
    static final String DEV_FALLBACK = "dev-only-change-me-in-env";

    @Bean(initMethod = "init")
    public SchemaInitializer schemaInitializer(JdbcTemplate jdbc) {
        return new SchemaInitializer(jdbc);
    }

    @Bean
    public IUserRepository userRepository(JdbcTemplate jdbc, SchemaInitializer schema) {
        return new JdbcUserRepository(jdbc);
    }

    @Bean
    public IKycRepository kycRepository(JdbcTemplate jdbc, SchemaInitializer schema) {
        return new JdbcKycRepository(jdbc);
    }

    @Bean
    public IAuditLogRepository auditLogRepository(JdbcTemplate jdbc, SchemaInitializer schema) {
        return new JdbcAuditLogRepository(jdbc);
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public ComplianceRuleEngine complianceRuleEngine() {
        return ComplianceRuleEngine.defaultEngine();
    }

    @Bean
    public PiiHasher piiHasher(@Value("${app.pii-pepper:}") String pepper) {
        return new PiiHasher(orFallback(pepper));
    }

    @Bean
    public AuthToken authToken(@Value("${app.session-secret:}") String secret) {
        return new AuthToken(orFallback(secret));
    }

    static String orFallback(String value) {
        return value == null || value.isBlank() ? DEV_FALLBACK : value.trim();
    }

    @Bean
    public KycAnalyzer kycAnalyzer(ComplianceRuleEngine engine, PiiHasher hasher) {
        return new KycAnalyzer(engine, hasher);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir:uploads}") String uploadDir) {
        return new FileStorage(Path.of(uploadDir));
    }

    @Bean
    public HttpSender httpSender() {
        return new JdkHttpSender(Duration.ofSeconds(90));
    }

    /** Memakai server AI bila OPENAI_ENDPOINT dan OPENAI_KEY diisi; jika tidak, mode offline dengan generator bawaan. */
    @Bean
    public IKycAiService kycAiService(HttpSender sender,
                                      @Value("${app.openai.endpoint:}") String endpoint,
                                      @Value("${app.openai.key:}") String key,
                                      @Value("${app.openai.model:gpt-4o-mini}") String model) {
        if (aiConfigured(endpoint, key)) {
            return new OpenAiKycService(sender, endpoint.trim(), key.trim(), model);
        }
        return new InMemoryKycAiService();
    }

    static boolean aiConfigured(String endpoint, String key) {
        return endpoint != null && !endpoint.isBlank() && key != null && !key.isBlank() && !"key".equals(key.trim());
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository users) {
        return new AuthUseCase(users);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository users) {
        return new UserUseCase(users);
    }

    @Bean
    public KycUseCase kycUseCase(IKycRepository repo, IAuditLogRepository audit, KycAnalyzer analyzer, Clock clock) {
        return new KycUseCase(repo, audit, analyzer, clock);
    }

    @Bean
    public KycAiUseCase kycAiUseCase(IKycAiService ai, IKycRepository repo, KycAnalyzer analyzer, Clock clock) {
        return new KycAiUseCase(ai, repo, analyzer, clock);
    }

    /**
     * Seed saat aplikasi mulai: admin dari ROOT_USERNAME / ROOT_PASSWORD, lalu 4 berkas contoh (generator offline, tanpa
     * memanggil server AI) bila admin belum punya berkas dan SEED_DEMO tidak dimatikan.
     */
    @Bean
    public ApplicationRunner seeder(AuthUseCase auth, KycUseCase kyc, IKycRepository repo, KycAnalyzer analyzer, Clock clock,
                                    @Value("${app.root-username:admin}") String username,
                                    @Value("${app.root-password:admin}") String password,
                                    @Value("${app.seed-demo:true}") boolean seedDemo) {
        return args -> {
            User admin = auth.seedAdmin(username, password, "Supervisor");
            if (seedDemo && kyc.list(admin, ListQuery.defaults()).isEmpty()) {
                KycAiUseCase offline = new KycAiUseCase(new InMemoryKycAiService(), repo, analyzer, clock);
                kyc.saveAll(admin, offline.generate(admin, Scenario.MIXED, 4, ""));
            }
        };
    }
}
