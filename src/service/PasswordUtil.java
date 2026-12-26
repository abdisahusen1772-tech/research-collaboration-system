package service;

import storage.AppException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Standard-JDK salted PBKDF2WithHmacSHA256 password hashing utility.
 * Never stores plain-text passwords and uses constant-time comparison.
 */
public final class PasswordUtil {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH_BITS = 256;
    private static final int SALT_BYTES = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {}

    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    public static String hashPassword(String plainPassword, String base64Salt) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new AppException("Password cannot be empty.");
        }
        try {
            byte[] salt = Base64.getDecoder().decode(base64Salt);
            PBEKeySpec spec = new PBEKeySpec(plainPassword.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] derived = factory.generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(derived);
        } catch (Exception ex) {
            throw new AppException("Unable to hash password securely.", ex);
        }
    }

    public static boolean verifyPassword(String plainPassword, String storedHash, String storedSalt) {
        if (plainPassword == null || storedHash == null || storedSalt == null) {
            return false;
        }
        try {
            String candidate = hashPassword(plainPassword, storedSalt);
            byte[] a = Base64.getDecoder().decode(candidate);
            byte[] b = Base64.getDecoder().decode(storedHash);
            return MessageDigest.isEqual(a, b);
        } catch (Exception ex) {
            return false;
        }
    }
}
