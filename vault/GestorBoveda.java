package vault;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GestorBoveda {

    public enum Tipo {
        CREDENCIAL, NOTA
    }

    private final Path carpetaSecretos = Path.of("vault_data", "secretos");
    private final Path archivoMaestro = Path.of("vault_data", "maestro.hash");

    private final Cifrable cifrador;   // depende de la interfaz, no de CifradorXor
    private String claveMaestra;       // solo en memoria; en disco va su hash

    public GestorBoveda(Cifrable cifrador) throws IOException {
        this.cifrador = cifrador;
        Files.createDirectories(carpetaSecretos);
    }

    // ----- Clave maestra -----

    public boolean existeBoveda() {
        return Files.exists(archivoMaestro);
    }

    public void crearBoveda(String clave) throws IOException {
        if (clave.length() < 4) {
            throw new IllegalArgumentException("La clave maestra debe tener al menos 4 caracteres");
        }
        Files.writeString(archivoMaestro, Hasheador.hasheador(clave));
        claveMaestra = clave;
    }

    public boolean login(String clave) throws IOException {
        boolean correcta = Hasheador.hasheador(clave).equals(Files.readString(archivoMaestro).trim());
        if (correcta) {
            claveMaestra = clave;
        }
        return correcta;
    }

    // Recifrado: cada secreto se descifra con la clave vieja y se cifra con la nueva
    public void cambiarClaveMaestra(String claveActual, String claveNueva) throws IOException {
        if (!login(claveActual)) {
            throw new IllegalArgumentException("La clave actual es incorrecta");
        }
        crearBoveda(claveNueva);
        for (Secreto secreto : listar()) {
            String textoPlano = cifrador.descifrar(secreto.getContenidoCifrado(), claveActual);
            secreto.setContenidoCifrado(cifrador.cifrar(textoPlano, claveNueva));
            guardar(secreto);
        }
    }

    // ----- Cifrado con la clave de la sesion -----

    public String cifrar(String textoPlano) {
        return cifrador.cifrar(textoPlano, claveMaestra);
    }

    public String descifrarContenido(Secreto secreto) {
        return cifrador.descifrar(secreto.getContenidoCifrado(), claveMaestra);
    }

    public void cambiarNombre(Secreto secreto, String nombre) {
        secreto.setNombre(nombre);
        secreto.setHashNombre(Secreto.calcularHashNombre(nombre));
    }

    public void cambiarContenido(Secreto secreto, String textoPlano) {
        secreto.setContenidoCifrado(cifrar(textoPlano));
    }

    // ----- CRUD: un archivo S-<timestamp>.txt por secreto, con lineas clave=valor -----

    public void crear(Secreto secreto) throws IOException {
        guardar(secreto);
    }

    public void modificar(Secreto secreto) throws IOException {
        guardar(secreto);
    }

    public boolean eliminar(String id) throws IOException {
        return Files.deleteIfExists(archivoDe(id));
    }

    public Secreto leer(String id) throws IOException {
        Path archivo = archivoDe(id);
        if (!Files.exists(archivo)) {
            throw new IllegalArgumentException("No existe un secreto con ID " + id);
        }
        Map<String, String> datos = new HashMap<>();
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            int igual = linea.indexOf('=');   // el primer '=', porque el Base64 puede terminar en '='
            datos.put(linea.substring(0, igual), linea.substring(igual + 1));
        }
        if (datos.get("tipo").equals("CREDENCIAL")) {
            return new Credencial(id, datos.get("nombre"), datos.get("hashNombre"),
                    datos.get("contenidoCifrado"), datos.get("usuario"), datos.get("servicio"));
        }
        return new NotaTexto(id, datos.get("nombre"), datos.get("hashNombre"),
                datos.get("contenidoCifrado"), datos.get("categoria"));
    }

    public Secreto[] listar() throws IOException {
        List<Secreto> secretos = new ArrayList<>();
        try (var archivos = Files.list(carpetaSecretos)) {
            for (Path archivo : archivos.sorted().toList()) {
                secretos.add(leer(archivo.getFileName().toString().replace(".txt", "")));
            }
        }
        return secretos.toArray(new Secreto[0]);
    }

    // ----- Busquedas (sobrecarga) -----

    // Compara hashes: no descifra nada
    public Secreto[] buscar(String nombre) throws IOException {
        String hashBuscado = Secreto.calcularHashNombre(nombre);
        List<Secreto> encontrados = new ArrayList<>();
        for (Secreto secreto : listar()) {
            if (secreto.getHashNombre().equals(hashBuscado)) {
                encontrados.add(secreto);
            }
        }
        return encontrados.toArray(new Secreto[0]);
    }

    public Secreto[] buscar(Tipo tipo) throws IOException {
        List<Secreto> encontrados = new ArrayList<>();
        for (Secreto secreto : listar()) {
            if (tipoDe(secreto) == tipo) {
                encontrados.add(secreto);
            }
        }
        return encontrados.toArray(new Secreto[0]);
    }

    // ----- Auxiliares -----

    private Path archivoDe(String id) {
        return carpetaSecretos.resolve(id + ".txt");
    }

    private Tipo tipoDe(Secreto secreto) {
        return secreto instanceof Credencial ? Tipo.CREDENCIAL : Tipo.NOTA;
    }

    private void guardar(Secreto secreto) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add("id=" + secreto.getId());
        lineas.add("tipo=" + tipoDe(secreto));
        lineas.add("nombre=" + secreto.getNombre());
        lineas.add("hashNombre=" + secreto.getHashNombre());
        lineas.add("contenidoCifrado=" + secreto.getContenidoCifrado());
        if (secreto instanceof Credencial credencial) {
            lineas.add("usuario=" + credencial.getUsuario());
            lineas.add("servicio=" + credencial.getServicio());
        } else if (secreto instanceof NotaTexto nota) {
            lineas.add("categoria=" + nota.getCategoria());
        }
        Files.write(archivoDe(secreto.getId()), lineas, StandardCharsets.UTF_8);
    }
}
