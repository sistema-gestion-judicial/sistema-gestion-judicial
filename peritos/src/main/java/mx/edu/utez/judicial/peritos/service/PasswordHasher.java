package mx.edu.utez.judicial.peritos.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordHasher {

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final String SEPARATOR = ":";
    private static final int STORED_PARTS = 3;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    public static String hash(String password) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return ITERATIONS + SEPARATOR + encode(salt) + SEPARATOR + encode(derive(password, salt, ITERATIONS));
    }

    public static boolean matches(String password, String storedHash) {
        String[] parts = storedHash.split(SEPARATOR);
        if (parts.length != STORED_PARTS) {
            throw new IllegalArgumentException("The stored hash must have the form iterations:salt:hash");
        }
        byte[] expected = decode(parts[2]);
        return MessageDigest.isEqual(derive(password, decode(parts[1]), Integer.parseInt(parts[0])), expected);
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("The JDK could not compute " + ALGORITHM, e);
        }
    }

    private static String encode(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);
    }

    private static byte[] decode(String text) {
        return Base64.getDecoder().decode(text);
    }
}
