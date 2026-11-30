package vault;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

// Cifra con XOR byte a byte usando la clave de forma circular (i % clave.length).
// Como (A XOR B) XOR B = A, el mismo xor sirve para cifrar y para descifrar.
public class CifradorXor implements Cifrable {

    @Override
    public String cifrar(String textoPlano, String claveMaestra) {
        byte[] datos = textoPlano.getBytes(StandardCharsets.UTF_8);
        byte[] cifrado = xor(datos, claveMaestra);
        // Base64 para que los bytes se puedan guardar como texto en el archivo
        return Base64.getEncoder().encodeToString(cifrado);
    }

    @Override
    public String descifrar(String textoCifradoBase64, String claveMaestra) {
        byte[] cifrado = Base64.getDecoder().decode(textoCifradoBase64);
        byte[] datos = xor(cifrado, claveMaestra);
        return new String(datos, StandardCharsets.UTF_8);
    }

    private byte[] xor(byte[] datos, String claveMaestra) {
        byte[] clave = claveMaestra.getBytes(StandardCharsets.UTF_8);
        byte[] resultado = new byte[datos.length];
        for (int i = 0; i < datos.length; i++) {
            resultado[i] = (byte) (datos[i] ^ clave[i % clave.length]);
        }
        return resultado;
    }
}
