package org.delcom.ifs25034springboot.adapter.ai;

import org.delcom.ifs25034springboot.domain.FallbackExplainer;
import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.MutationPattern;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import org.delcom.ifs25034springboot.domain.entity.Segment;
import org.delcom.ifs25034springboot.domain.repository.IKycAiService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * AI tiruan yang deterministik. Dipakai pada unit test dan sebagai mode offline ketika OPENAI_KEY belum diisi.
 * Semua nama, NIK, dan nomor HP adalah fiktif.
 */
public class InMemoryKycAiService implements IKycAiService {
    private static final String[] FIRST = {"Andi", "Budi", "Citra", "Dewi", "Eko", "Fitri", "Gita", "Hendra", "Indah",
            "Joko", "Kiki", "Lestari", "Maya", "Nando", "Oki", "Putri"};
    private static final String[] LAST = {"Siregar", "Tampubolon", "Nasution", "Simanjuntak", "Harahap", "Lubis",
            "Sitorus", "Pasaribu", "Saragih", "Purba", "Manurung", "Hutapea"};

    private final AtomicInteger counter = new AtomicInteger();

    @Override
    public List<KycInput> generateProfiles(Scenario scenario, int count, String prompt) {
        int base = counter.getAndAdd(count);
        List<KycInput> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int n = base + i;
            if (scenario == Scenario.INFORMAL) {
                out.add(i % 2 == 0 ? gig(n) : umkm(n));
            } else if (scenario == Scenario.MULE_NETWORK) {
                out.add(muleMember(n, i, base));
            } else if (scenario == Scenario.PEP_CORPORATE) {
                out.add(i % 2 == 0 ? official(n) : corporate(n));
            } else {
                out.add(mixed(n, i, base));
            }
        }
        return out;
    }

    @Override
    public List<AiExplanation> explain(List<RedactedProfile> profiles) {
        return profiles.stream().map(FallbackExplainer::explain).toList();
    }

    private KycInput mixed(int n, int i, int base) {
        int kind = i % 4;
        if (kind == 0) {
            return employee(n);
        }
        if (kind == 1) {
            return gig(n);
        }
        if (kind == 2) {
            return umkm(n);
        }
        return muleMember(n, 0, base + 1000 + n);
    }

    private static String name(int n) {
        return FIRST[n % FIRST.length] + " " + LAST[(n * 5 + 3) % LAST.length];
    }

    private static String nik(int n) {
        return "1271" + String.format("%012d", 480_000_000_000L + n * 104_729L);
    }

    private static String phone(int n) {
        return "0812" + String.format("%08d", 10_000_000L + n * 37L);
    }

    private KycInput employee(int n) {
        long income = 4_500_000L + (n % 5) * 750_000L;
        return new KycInput(name(n), nik(n), phone(n), "DEV-EMP-" + n, true, Segment.KARYAWAN,
                "Staf Administrasi", "Jasa perkantoran", income, income * 12 / 10, "Menerima gaji dan menabung",
                MutationPattern.CONSISTENT, 0, 0, 0, false, false, false, null);
    }

    private KycInput gig(int n) {
        return new KycInput(name(n), nik(n), phone(n), "DEV-GIG-" + n, true, Segment.GIG_ECONOMY,
                "Pengemudi Ojek Daring", "Transportasi", 0, 6_000_000L, "Menerima pendapatan mitra aplikasi dan menabung",
                MutationPattern.CONSISTENT, 280_000L + (n % 5) * 20_000L, 24, 1_800_000L, true, false, false, null);
    }

    private KycInput umkm(int n) {
        return new KycInput(name(n), nik(n), phone(n), "DEV-UMKM-" + n, true, Segment.UMKM_QRIS,
                "Pedagang Warung Kelontong", "Perdagangan eceran", 0, 14_000_000L, "Menerima pembayaran QRIS dari pelanggan",
                MutationPattern.CONSISTENT, 600_000L, 28, 9_000_000L, true, false, false, null);
    }

    private KycInput muleMember(int n, int i, int base) {
        String sharedPhone = "0813" + String.format("%08d", 55_000_000L + base);
        return new KycInput(name(n), nik(n), i % 2 == 0 ? sharedPhone : phone(n), "DEV-NET-" + base, false,
                Segment.GIG_ECONOMY, "Freelancer", "Jasa daring", 2_000_000L, 45_000_000L,
                "Menerima transfer usaha online", MutationPattern.RAPID_SMALL_DEPOSITS, 0, 0, 0, false, i % 3 == 2, false, null);
    }

    private KycInput official(int n) {
        return new KycInput(name(n), nik(n), phone(n), "DEV-PEP-" + n, true, Segment.KARYAWAN,
                "Kepala Dinas Pekerjaan Umum", "Pemerintahan daerah", 18_000_000L, 120_000_000L,
                "Pengelolaan dana pribadi dan investasi", MutationPattern.CONSISTENT, 0, 0, 0, false, false, false, null);
    }

    private KycInput corporate(int n) {
        return new KycInput("PT " + LAST[n % LAST.length] + " Mineral", nik(n), phone(n), "DEV-CORP-" + n, true,
                Segment.KORPORASI, "Direktur Utama", "Pertambangan batubara", 85_000_000L, 600_000_000L,
                "Operasional dan pembayaran pemasok", MutationPattern.CONSISTENT, 0, 0, 0, false, false, n % 3 == 0, null);
    }
}
