package org.delcom.ifs25034springboot.adapter.ai;

/** Abstraksi pengiriman HTTP POST agar adapter AI bisa dites tanpa server nyata. */
@FunctionalInterface
public interface HttpSender {
    String post(String url, String bearerToken, String jsonBody);
}
