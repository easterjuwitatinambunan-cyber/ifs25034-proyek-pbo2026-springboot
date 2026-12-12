package org.delcom.ifs25034springboot.domain.entity;

import java.util.List;

/** Penjelasan AI untuk satu profil: narasi + pertanyaan video call. */
public record AiExplanation(String narrative, List<String> questions) {
}
