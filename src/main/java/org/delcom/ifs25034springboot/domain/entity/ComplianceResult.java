package org.delcom.ifs25034springboot.domain.entity;

import java.util.List;

/** Hasil klasifikasi SDD/CDD/EDD. */
public record ComplianceResult(ComplianceTier tier, List<String> extraDocuments, List<String> reasons) {
}
