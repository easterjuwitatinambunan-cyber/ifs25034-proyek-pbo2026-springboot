package org.delcom.ifs25034springboot.domain.entity;

/** Kriteria daftar: pencarian, filter, urutan. */
public record ListQuery(SortOption sort, StatusFilter status, RiskLevelFilter risk, TierFilter tier, String text) {

    public static ListQuery defaults() {
        return new ListQuery(SortOption.NEWEST_FIRST, StatusFilter.ALL, RiskLevelFilter.ALL, TierFilter.ALL, "");
    }
}
