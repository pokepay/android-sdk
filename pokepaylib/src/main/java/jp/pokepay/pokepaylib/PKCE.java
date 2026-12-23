package jp.pokepay.pokepaylib;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

final class PKCE {
    private static final SecureRandom random = new SecureRandom();

    private PKCE() {
    }

    // Also used for state, which the server appends to the redirect without URL-encoding it,
    // so the value must be URL-safe as generated
    static String randomBase64Url() {
        final byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return base64Url(bytes);
    }

    static String codeChallenge(String codeVerifier) {
        try {
            final MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return base64Url(sha256.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Broken VM does not support SHA-256");
        }
    }

    // java.util.Base64 rather than android.util.Base64, which is a stub in JVM unit tests
    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
