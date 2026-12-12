package org.delcom.ifs25034springboot.domain.repository;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import java.util.List;

public interface IKycRepository extends IRepository<KycSubmission, Integer> {
    List<KycSubmission> findByUserId(int userId);
}
