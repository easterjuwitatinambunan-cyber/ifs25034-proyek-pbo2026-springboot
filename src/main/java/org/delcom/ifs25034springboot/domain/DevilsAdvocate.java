package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.BalancedView;
import org.delcom.ifs25034springboot.domain.entity.RiskFactor;
import java.util.ArrayList;
import java.util.List;

/**
 * Dua sudut pandang berimbang (alasan lolos vs red flag) yang diturunkan langsung dari rincian faktor skor,
 * sehingga tidak ada alasan karangan.
 */
public final class DevilsAdvocate {
    private DevilsAdvocate() {
    }

    public static BalancedView build(List<RiskFactor> factors) {
        List<String> mitigations = new ArrayList<>();
        List<String> redFlags = new ArrayList<>();
        for (RiskFactor f : factors) {
            if (f.points() < 0) {
                mitigations.add(f.label() + ": " + f.explanation());
            } else if (f.points() > 0) {
                redFlags.add(f.label() + " (+" + f.points() + "): " + f.explanation());
            }
        }
        if (mitigations.isEmpty()) {
            mitigations.add("Belum ada faktor mitigasi tercatat; mintakan bukti pendukung tambahan.");
        }
        if (redFlags.isEmpty()) {
            redFlags.add("Tidak ada red flag pada aturan yang diterapkan.");
        }
        return new BalancedView(mitigations, redFlags);
    }
}
