package org.delcom.ifs25034springboot.domain.repository;

import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import java.util.List;

public interface IAuditLogRepository extends IRepository<AuditLog, Integer> {
    List<AuditLog> findBySubmissionId(int submissionId);
}
