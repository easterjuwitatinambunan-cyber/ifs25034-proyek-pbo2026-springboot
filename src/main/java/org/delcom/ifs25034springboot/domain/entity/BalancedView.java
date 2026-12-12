package org.delcom.ifs25034springboot.domain.entity;

import java.util.List;

/** Dua sudut pandang berimbang untuk panel Devil's Advocate. */
public record BalancedView(List<String> mitigations, List<String> redFlags) {
}
