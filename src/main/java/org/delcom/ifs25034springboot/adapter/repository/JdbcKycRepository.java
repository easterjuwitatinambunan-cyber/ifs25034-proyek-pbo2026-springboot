package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.adapter.ai.MiniJson;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.KycStatus;
import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcKycRepository extends JdbcRepository<KycSubmission> implements IKycRepository {
    private static final String[] COLUMNS = {
            "user_id", "applicant_name", "nik_masked", "phone_hash", "device_id", "address_verifiable", "segment",
            "occupation", "sector", "declared_income", "expected_mutation", "account_purpose", "mutation_pattern",
            "daily_revenue", "work_days_per_month", "monthly_cost", "alt_evidence_complete", "doc_suspicious",
            "pep_related", "doc_path", "risk_score", "risk_level", "risk_factors_json", "compliance_tier",
            "extra_documents_json", "cluster_id", "cluster_size", "recommended_limit", "net_cashflow", "narrative",
            "call_questions_json", "status", "decision_reason", "decision_memo", "decided_at", "created_at"};

    public JdbcKycRepository(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String table() {
        return "kyc_submissions";
    }

    @Override
    protected String[] columns() {
        return COLUMNS;
    }

    @Override
    protected Object[] params(KycSubmission s) {
        return new Object[]{
                s.getUserId(), s.getApplicantName(), s.getNikMasked(), s.getPhoneHash(), s.getDeviceId(),
                s.isAddressVerifiable(), s.getSegment().name(), s.getOccupation(), s.getSector(),
                s.getDeclaredIncome(), s.getExpectedMutation(), s.getAccountPurpose(), s.getMutationPattern().name(),
                s.getDailyRevenue(), s.getWorkDaysPerMonth(), s.getMonthlyCost(), s.isAltEvidenceComplete(),
                s.isDocSuspicious(), s.isPepRelated(), s.getDocPath(), s.getRiskScore(), s.getRiskLevel().name(),
                factorsToJson(s.getRiskFactors()), s.getComplianceTier().name(), MiniJson.write(s.getExtraDocuments()),
                s.getClusterId(), s.getClusterSize(), s.getRecommendedLimit(), s.getNetCashflow(), s.getNarrative(),
                MiniJson.write(s.getCallQuestions()), s.getStatus().name(), s.getDecisionReason(), s.getDecisionMemo(),
                s.getDecidedAt(), s.getCreatedAt()};
    }

    @Override
    protected RowMapper<KycSubmission> mapper() {
        return this::map;
    }

    private KycSubmission map(ResultSet rs, int row) throws SQLException {
        KycSubmission s = new KycSubmission();
        s.setId(rs.getInt("id"));
        s.setUserId(rs.getInt("user_id"));
        s.setApplicantName(rs.getString("applicant_name"));
        s.setNikMasked(rs.getString("nik_masked"));
        s.setPhoneHash(rs.getString("phone_hash"));
        s.setDeviceId(rs.getString("device_id"));
        s.setAddressVerifiable(rs.getBoolean("address_verifiable"));
        s.setSegment(Segment.valueOf(rs.getString("segment")));
        s.setOccupation(rs.getString("occupation"));
        s.setSector(rs.getString("sector"));
        s.setDeclaredIncome(rs.getLong("declared_income"));
        s.setExpectedMutation(rs.getLong("expected_mutation"));
        s.setAccountPurpose(rs.getString("account_purpose"));
        s.setMutationPattern(MutationPattern.valueOf(rs.getString("mutation_pattern")));
        s.setDailyRevenue(rs.getLong("daily_revenue"));
        s.setWorkDaysPerMonth(rs.getInt("work_days_per_month"));
        s.setMonthlyCost(rs.getLong("monthly_cost"));
        s.setAltEvidenceComplete(rs.getBoolean("alt_evidence_complete"));
        s.setDocSuspicious(rs.getBoolean("doc_suspicious"));
        s.setPepRelated(rs.getBoolean("pep_related"));
        s.setDocPath(rs.getString("doc_path"));
        s.setRiskScore(rs.getInt("risk_score"));
        s.setRiskLevel(RiskLevel.valueOf(rs.getString("risk_level")));
        s.setRiskFactors(factorsFromJson(rs.getString("risk_factors_json")));
        s.setComplianceTier(ComplianceTier.valueOf(rs.getString("compliance_tier")));
        s.setExtraDocuments(stringsFromJson(rs.getString("extra_documents_json")));
        int clusterId = rs.getInt("cluster_id");
        s.setClusterId(rs.wasNull() ? null : clusterId);
        s.setClusterSize(rs.getInt("cluster_size"));
        s.setRecommendedLimit(rs.getLong("recommended_limit"));
        s.setNetCashflow(rs.getLong("net_cashflow"));
        s.setNarrative(rs.getString("narrative"));
        s.setCallQuestions(stringsFromJson(rs.getString("call_questions_json")));
        s.setStatus(KycStatus.valueOf(rs.getString("status")));
        s.setDecisionReason(rs.getString("decision_reason"));
        s.setDecisionMemo(rs.getString("decision_memo"));
        Timestamp decided = rs.getTimestamp("decided_at");
        s.setDecidedAt(decided == null ? null : decided.toLocalDateTime());
        s.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return s;
    }

    static String factorsToJson(List<RiskFactor> factors) {
        List<Object> items = new ArrayList<>();
        for (RiskFactor f : factors) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", f.code());
            m.put("label", f.label());
            m.put("points", f.points());
            m.put("explanation", f.explanation());
            items.add(m);
        }
        return MiniJson.write(items);
    }

    static List<RiskFactor> factorsFromJson(String json) {
        List<RiskFactor> out = new ArrayList<>();
        for (Object item : (List<?>) MiniJson.parse(json)) {
            Map<?, ?> m = (Map<?, ?>) item;
            out.add(new RiskFactor(String.valueOf(m.get("code")), String.valueOf(m.get("label")),
                    ((Number) m.get("points")).intValue(), String.valueOf(m.get("explanation"))));
        }
        return out;
    }

    static List<String> stringsFromJson(String json) {
        List<String> out = new ArrayList<>();
        for (Object item : (List<?>) MiniJson.parse(json)) {
            out.add(String.valueOf(item));
        }
        return out;
    }

    @Override
    public List<KycSubmission> findByUserId(int userId) {
        return jdbc.query("SELECT * FROM kyc_submissions WHERE user_id = ? ORDER BY id", mapper(), userId);
    }
}
