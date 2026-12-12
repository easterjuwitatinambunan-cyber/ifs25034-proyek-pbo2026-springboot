package org.delcom.ifs25034springboot.adapter.repository;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import org.delcom.ifs25034springboot.domain.repository.IKycRepository;
import java.util.List;

public class InMemoryKycRepository extends InMemoryRepository<KycSubmission> implements IKycRepository {
    @Override
    public synchronized List<KycSubmission> findByUserId(int userId) {
        return store.values().stream().filter(s -> s.getUserId() == userId).toList();
    }
}
