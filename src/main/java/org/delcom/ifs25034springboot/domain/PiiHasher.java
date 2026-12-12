package org.delcom.ifs25034springboot.domain;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA256 dengan pepper rahasia. Deterministik (nomor HP yang sama menghasilkan hash yang sama sehingga kluster bisa dicocokkan)
 * tetapi tidak bisa dibalik atau ditebak tanpa pepper. Bukan untuk password.
 */
public class PiiHasher {
    private static final String HMAC = "HmacSHA256";
    private final byte[] key;

    public PiiHasher(String pepper) {
        if (pepper == null || pepper.isBlank()) {
            throw new IllegalArgumentException("Pepper wajib diisi");
        }
        this.key = pepper.getBytes(StandardCharsets.UTF_8);
    }

    public String hash(String value) {
        return hash(value, HMAC);
    }

    String hash(String value, String algorithm) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(key, algorithm));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC gagal: " + algorithm, e);
        }
    }
}
