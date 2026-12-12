package org.delcom.ifs25034springboot.domain.repository;

import org.delcom.ifs25034springboot.domain.entity.AiExplanation;
import org.delcom.ifs25034springboot.domain.entity.KycInput;
import org.delcom.ifs25034springboot.domain.entity.RedactedProfile;
import org.delcom.ifs25034springboot.domain.entity.Scenario;
import java.util.List;

/**
 * Port AI. Skor risiko TIDAK pernah dihitung di sini: AI hanya membuat data simulasi
 * dan menjelaskan profil yang sudah dianonimkan.
 */
public interface IKycAiService {
    /** Membuat data simulasi (semua fiktif) sesuai skenario dan instruksi tambahan (boleh kosong). */
    List<KycInput> generateProfiles(Scenario scenario, int count, String prompt);

    /** Membuat narasi dan 3 pertanyaan video call untuk tiap profil teranonimkan, urutan sama dengan masukan. */
    List<AiExplanation> explain(List<RedactedProfile> profiles);
}
