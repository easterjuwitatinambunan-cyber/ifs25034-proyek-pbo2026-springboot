package org.delcom.ifs25034springboot.domain;

import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.ComplianceTier;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.entity.RiskLevel;
import java.util.List;

/**
 * Penjelasan deterministik. Dipakai InMemoryKycAiService, dan sebagai cadangan bila keluaran AI
 * tidak lolos validasi (mis. pertanyaan tidak tepat tiga).
 */
public final class FallbackExplainer {
    private FallbackExplainer() {
    }

    public static AiExplanation explain(RedactedProfile p) {
        String factors = p.factors().isEmpty() ? "tidak ada faktor risiko tercatat" : String.join("; ", p.factors());
        String narrative = p.label() + ": " + p.segment().label() + ", pekerjaan " + p.occupation() + " di sektor "
                + p.sector() + ". Skor risiko " + p.riskScore() + "/100 (" + p.level().label() + "), jalur "
                + p.tier().label() + ". Faktor: " + factors + ".";
        return new AiExplanation(narrative, List.of(q1(p), q2(p), q3(p)));
    }

    private static String q1(RedactedProfile p) {
        if (p.pattern() == MutationPattern.PURPOSE_MISMATCH) {
            return "Anda menyebut tujuan rekening \"" + p.purpose()
                    + "\". Bagaimana pola setoran dan penarikan yang Anda harapkan sejalan dengan tujuan itu?";
        }
        if (p.pattern() == MutationPattern.RAPID_SMALL_DEPOSITS) {
            return "Dari mana asal setoran-setoran kecil yang Anda harapkan, dan ke mana dana akan dipindahkan setelah masuk?";
        }
        return "Mohon jelaskan sumber penghasilan utama Anda dan seberapa rutin penghasilan itu masuk setiap bulan.";
    }

    private static String q2(RedactedProfile p) {
        if (p.segment().isInformal()) {
            return "Dapatkah Anda menunjukkan bukti usaha atau pendapatan terbaru, misalnya catatan pembukuan, riwayat QRIS, atau akun mitra?";
        }
        return "Siapa pemberi kerja atau mitra usaha utama Anda, dan sudah berapa lama Anda bekerja di sana?";
    }

    private static String q3(RedactedProfile p) {
        if (p.pep()) {
            return "Apakah Anda atau keluarga dekat menjabat atau pernah menjabat sebagai pejabat publik, dan dari mana asal kekayaan Anda?";
        }
        if (p.level() == RiskLevel.HIGH || p.tier() == ComplianceTier.EDD) {
            return "Apakah rekening ini akan dipakai pihak lain, atau adakah yang pernah meminta Anda membuka rekening dengan imbalan?";
        }
        return "Apakah Anda memiliki rencana transaksi besar dalam tiga bulan ke depan, dan untuk keperluan apa?";
    }
}
