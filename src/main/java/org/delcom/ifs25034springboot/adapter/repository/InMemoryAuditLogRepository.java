package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.AuditLog;
import org.delcom.ifs25034springboot.domain.repository.IAuditLogRepository;
import java.util.List;

public class InMemoryAuditLogRepository extends InMemoryRepository<AuditLog> implements IAuditLogRepository {
    @Override
    public synchronized List<AuditLog> findBySubmissionId(int submissionId) {
        return store.values().stream().filter(a -> a.getSubmissionId() == submissionId).toList();
    }
}
