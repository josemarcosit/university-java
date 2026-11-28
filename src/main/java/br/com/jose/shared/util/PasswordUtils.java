package br.com.jose.shared.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class PasswordUtils {

    private static final int ITERATIONS = 120_000;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtils() {
        // classe utilitária: nunca instanciar
    }

    /**
     * Gera um hash com salt aleatorio usando PBKDF2-SHA256.
     */
    public static String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("Senha não pode ser vazia.");
        }
        try {
            byte[] salt = new byte[16];
            RANDOM.nextBytes(salt);
            byte[] derivedKey = derive(rawPassword, salt, ITERATIONS);
            return "PBKDF2:" + ITERATIONS + ":"
                    + Base64.getEncoder().encodeToString(salt) + ":"
                    + Base64.getEncoder().encodeToString(derivedKey);
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Algoritmo seguro de senha indisponível nesta JVM.", e);
        }
    }

    public static boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null) {
            throw new IllegalArgumentException("Senha não pode ser nula.");
        }
        if (storedHash == null) {
            return false;
        }
        try {
            if (storedHash.startsWith("PBKDF2:")) {
                String[] parts = storedHash.split(":", 4);
                if (parts.length != 4) {
                    return false;
                }
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expected = Base64.getDecoder().decode(parts[3]);
                byte[] actual = derive(rawPassword, salt, iterations);
                return MessageDigest.isEqual(expected, actual);
            }
            // Compatibilidade com bancos criados antes da Etapa 8.
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : encoded) {
                hex.append(String.format("%02x", b));
            }
            return MessageDigest.isEqual(
                    storedHash.getBytes(StandardCharsets.US_ASCII),
                    hex.toString().getBytes(StandardCharsets.US_ASCII));
        } catch (RuntimeException | java.security.GeneralSecurityException e) {
            return false;
        }
    }

    private static byte[] derive(String rawPassword, byte[] salt, int iterations)
            throws java.security.GeneralSecurityException {
        KeySpec spec = new PBEKeySpec(
                rawPassword.toCharArray(), salt, iterations, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return factory.generateSecret(spec).getEncoded();
    }
}