package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.KycSubmission;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Mengelompokkan pengajuan yang berbagi nomor HP (hash) atau perangkat.
 * Rekening penampung sering dibuka berkelompok, sehingga satu pengajuan saja tidak cukup untuk dinilai.
 */
public final class ClusterDetector {
    private ClusterDetector() {
    }

    /** Mengisi clusterId dan clusterSize pada setiap pengajuan. clusterId = id terkecil di kluster (0 bila belum tersimpan). */
    public static void assign(List<KycSubmission> list) {
        int n = list.size();
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i;
        }
        Map<String, Integer> seen = new HashMap<>();
        for (int i = 0; i < n; i++) {
            KycSubmission s = list.get(i);
            link(parent, seen, "P:" + s.getPhoneHash(), s.getPhoneHash(), i);
            link(parent, seen, "D:" + s.getDeviceId(), s.getDeviceId(), i);
        }

        Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            groups.computeIfAbsent(find(parent, i), k -> new ArrayList<>()).add(i);
        }
        for (List<Integer> group : groups.values()) {
            Integer clusterId = null;
            if (group.size() > 1) {
                clusterId = group.stream().map(i -> list.get(i).getId()).filter(Objects::nonNull)
                        .min(Integer::compare).orElse(0);
            }
            for (int i : group) {
                list.get(i).setClusterId(clusterId);
                list.get(i).setClusterSize(group.size());
            }
        }
    }

    private static void link(int[] parent, Map<String, Integer> seen, String key, String raw, int i) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        Integer previous = seen.putIfAbsent(key, i);
        if (previous != null) {
            parent[find(parent, previous)] = find(parent, i);
        }
    }

    private static int find(int[] parent, int x) {
        int cur = x;
        while (parent[cur] != cur) {
            parent[cur] = parent[parent[cur]];
            cur = parent[cur];
        }
        return cur;
    }
}
