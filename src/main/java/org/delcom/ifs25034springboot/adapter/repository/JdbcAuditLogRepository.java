package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.AuditAction;
import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.repository.IAuditLogRepository;
import java.sql.Timestamp;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcAuditLogRepository extends JdbcRepository<AuditLog> implements IAuditLogRepository {
    private static final String[] COLUMNS = {"submission_id", "actor_user_id", "actor_name", "action", "from_status",
            "to_status", "reason", "created_at"};

    public JdbcAuditLogRepository(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String table() {
        return "kyc_audit_logs";
    }

    @Override
    protected String[] columns() {
        return COLUMNS;
    }

    @Override
    protected Object[] params(AuditLog a) {
        return new Object[]{a.getSubmissionId(), a.getActorUserId(), a.getActorName(), a.getAction().name(),
                a.getFromStatus(), a.getToStatus(), a.getReason(), a.getCreatedAt()};
    }

    @Override
    protected RowMapper<AuditLog> mapper() {
        return (rs, row) -> {
            AuditLog a = new AuditLog();
            a.setId(rs.getInt("id"));
            a.setSubmissionId(rs.getInt("submission_id"));
            a.setActorUserId(rs.getInt("actor_user_id"));
            a.setActorName(rs.getString("actor_name"));
            a.setAction(AuditAction.valueOf(rs.getString("action")));
            a.setFromStatus(rs.getString("from_status"));
            a.setToStatus(rs.getString("to_status"));
            a.setReason(rs.getString("reason"));
            Timestamp ts = rs.getTimestamp("created_at");
            a.setCreatedAt(ts.toLocalDateTime());
            return a;
        };
    }

    @Override
    public List<AuditLog> findBySubmissionId(int submissionId) {
        return jdbc.query("SELECT * FROM kyc_audit_logs WHERE submission_id = ? ORDER BY id", mapper(), submissionId);
    }
}
