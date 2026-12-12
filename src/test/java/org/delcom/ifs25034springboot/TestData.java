package org.delcom.ifs25034springboot;

import org.delcom.ifs25034springboot.domain.ComplianceRuleEngine;
import org.delcom.ifs25034springboot.domain.KycAnalyzer;
import org.delcom.ifs25034springboot.domain.PiiHasher;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.entity.User;
import java.time.LocalDateTime;

/** Data uji bersama. */
public final class TestData {
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);
    public static final PiiHasher HASHER = new PiiHasher("pepper-uji");
    public static final KycAnalyzer ANALYZER = new KycAnalyzer(ComplianceRuleEngine.defaultEngine(), HASHER);

    private TestData() {
    }

    /** Pembangun input yang bisa diubah per field. */
    public static class In {
        public String name = "Budi Santoso";
        public String nik = "3201234567890001";
        public String phone = "081234567890";
        public String device = "DEV-1";
        public boolean address = true;
        public Segment segment = Segment.KARYAWAN;
        public String occupation = "Staf Administrasi";
        public String sector = "Jasa perkantoran";
        public long income = 5_000_000;
        public long mutation = 6_000_000;
        public String purpose = "Menerima gaji";
        public MutationPattern pattern = MutationPattern.CONSISTENT;
        public long daily = 0;
        public int workDays = 0;
        public long cost = 0;
        public boolean alt = false;
        public boolean doc = false;
        public boolean pep = false;
        public String docPath = null;

        public KycInput build() {
            return new KycInput(name, nik, phone, device, address, segment, occupation, sector, income, mutation,
                    purpose, pattern, daily, workDays, cost, alt, doc, pep, docPath);
        }
    }

    public static In in() {
        return new In();
    }

    public static KycSubmission analyzed(In in) {
        KycSubmission s = ANALYZER.create(1, in.build(), NOW);
        ANALYZER.analyze(s);
        return s;
    }

    public static KycSubmission analyzed() {
        return analyzed(in());
    }

    public static User user(int id, Role role) {
        User u = new User();
        u.setId(id);
        u.setUsername("user" + id);
        u.setName("Petugas " + id);
        u.setRole(role);
        return u;
    }
}
