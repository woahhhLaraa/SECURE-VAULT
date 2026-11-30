package vault;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// Recibe un texto y regresa su hash SHA-256 en hexadecimal
public class Hasheador {

    public static String hasheador(String texto) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(texto.getBytes(StandardCharsets.UTF_8));

            // Cada byte se escribe como 2 caracteres hexadecimales (ej. 10 -> "0a")
            String hexadecimal = "";
            for (byte b : hash) {
                hexadecimal += String.format("%02x", b);
            }
            return hexadecimal;
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 no esta disponible", e);
        }
    }
}
