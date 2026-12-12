package org.delcom.ifs25034springboot.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.delcom.ifs25034springboot.TestData;
import org.delcom.ifs25034springboot.adapter.ai.MiniJson;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryAuditLogRepository;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryKycRepository;
import org.delcom.ifs25034springboot.adapter.repository.InMemoryUserRepository;
import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.Role;
import org.delcom.ifs25034springboot.domain.entity.User;
import org.delcom.ifs25034springboot.domain.exception.DomainException;
import org.junit.jupiter.api.Test;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class MiniJsonAndRepositoryTest {

    @Test
    void parsesValues() {
        Object v = MiniJson.parse(" {\"a\": [1, -2, 3.5, 1e3, true, false, null, \"x\"], \"b\": {}, \"c\": []} ");
        Map<?, ?> m = (Map<?, ?>) v;
        List<?> a = (List<?>) m.get("a");
        assertEquals(1L, a.get(0));
        assertEquals(-2L, a.get(1));
        assertEquals(3.5, (Double) a.get(2), 0.0001);
        assertEquals(1000.0, (Double) a.get(3), 0.0001);
        assertEquals(Boolean.TRUE, a.get(4));
        assertEquals(Boolean.FALSE, a.get(5));
        assertEquals(null, a.get(6));
        assertEquals("x", a.get(7));
        assertTrue(((Map<?, ?>) m.get("b")).isEmpty());
        assertTrue(((List<?>) m.get("c")).isEmpty());
        assertEquals("s", MiniJson.parse("\"s\""));
    }

    @Test
    void parsesEscapes() {
        assertEquals("\" \\ / \b \f \n \r \t A", MiniJson.parse("\"\\\" \\\\ \\/ \\b \\f \\n \\r \\t \\u0041\""));
    }

    private static void bad(String text) {
        assertThrows(DomainException.class, () -> MiniJson.parse(text));
    }

    @Test
    void rejectsInvalidJson() {
        bad(null);
        bad("");
        bad("1 2");
        bad("\"abc");
        bad("\"a\\");
        bad("\"a\\q\"");
        bad("\"\\u00");
        bad("\"\\uZZZZ\"");
        bad("-");
        bad("tru");
        bad("fals");
        bad("nul");
        bad("x");
        bad("{1:2}");
        bad("{\"a\" 1}");
        bad("{\"a\":1 \"b\":2}");
        bad("{\"a\":1");
        bad("{");
        bad("[1 2]");
        bad("[1,");
        bad("[");
        bad("{\"a\":");
    }

    @Test
    void writesValues() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", null);
        m.put("i", 5);
        m.put("b", true);
        m.put("s", "a\"b\\c\n\r\t\u0001z");
        m.put("l", List.of(1, "x"));
        m.put("o", new StringBuilder("sb"));
        Set<Object> set = new LinkedHashSet<>();
        set.add(2);
        m.put("set", set);
        m.put("e", Map.of());
        assertEquals("{\"n\":null,\"i\":5,\"b\":true,\"s\":\"a\\\"b\\\\c\\n\\r\\t\\u0001z\",\"l\":[1,\"x\"],\"o\":\"sb\",\"set\":[2],\"e\":{}}",
                MiniJson.write(m));
        assertEquals("null", MiniJson.write(null));
        assertEquals("[]", MiniJson.write(List.of()));
        Object roundTrip = MiniJson.parse(MiniJson.write(m));
        assertNotNull(roundTrip);
    }

    @Test
    void userRepository() {
        InMemoryUserRepository repo = new InMemoryUserRepository();
        User a = new User();
        a.setUsername("a");
        User b = new User();
        b.setUsername("b");
        assertEquals(1, repo.save(a).getId());
        assertEquals(2, repo.save(b).getId());
        User preset = new User();
        preset.setId(10);
        preset.setUsername("c");
        repo.save(preset);
        User next = new User();
        next.setUsername("d");
        assertEquals(11, repo.save(next).getId());
        repo.save(a);
        assertEquals(1, a.getId());
        assertEquals(4, repo.findAll().size());
        assertTrue(repo.findById(2).isPresent());
        assertTrue(repo.findById(99).isEmpty());
        assertEquals("b", repo.findByUsername("b").orElseThrow().getUsername());
        assertTrue(repo.findByUsername("zzz").isEmpty());
        assertTrue(repo.deleteById(2));
        assertFalse(repo.deleteById(2));
        assertEquals(Role.USER, a.getRole());
    }

    @Test
    void kycAndAuditRepositories() {
        InMemoryKycRepository kyc = new InMemoryKycRepository();
        KycSubmission s1 = TestData.analyzed();
        KycSubmission s2 = TestData.analyzed();
        s2.setUserId(2);
        kyc.save(s1);
        kyc.save(s2);
        assertEquals(1, kyc.findByUserId(1).size());
        assertEquals(1, kyc.findByUserId(2).size());
        assertEquals(0, kyc.findByUserId(3).size());

        InMemoryAuditLogRepository audit = new InMemoryAuditLogRepository();
        AuditLog l1 = new AuditLog();
        l1.setSubmissionId(5);
        AuditLog l2 = new AuditLog();
        l2.setSubmissionId(6);
        audit.save(l1);
        audit.save(l2);
        assertEquals(1, audit.findBySubmissionId(5).size());
        assertEquals(0, audit.findBySubmissionId(7).size());
    }
}
