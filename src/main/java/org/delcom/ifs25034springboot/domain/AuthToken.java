package org.delcom.ifs25034springboot.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.OptionalInt;

/** Token cookie login bertanda tangan HMAC: userId.kedaluwarsa.tandatangan. Dipakai AuthSession untuk memulihkan sesi. */
public class AuthToken {
    private final PiiHasher signer;

    public AuthToken(String secret) {
        this.signer = new PiiHasher(secret);
    }

    public String issue(int userId, long expiresAtEpochSecond) {
        String payload = userId + "." + expiresAtEpochSecond;
        return payload + "." + sign(payload);
    }

    String sign(String payload) {
        return signer.hash(payload);
    }

    public OptionalInt verify(String token, long nowEpochSecond) {
        if (token == null) {
            return OptionalInt.empty();
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            return OptionalInt.empty();
        }
        byte[] expected = sign(parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, parts[2].getBytes(StandardCharsets.UTF_8))) {
            return OptionalInt.empty();
        }
        try {
            if (Long.parseLong(parts[1]) < nowEpochSecond) {
                return OptionalInt.empty();
            }
            return OptionalInt.of(Integer.parseInt(parts[0]));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
