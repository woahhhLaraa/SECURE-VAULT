package vault;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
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
        String hashGuardado = Files.readString(archivoMaestro).trim();
        String hashIngresado = Hasheador.hasheador(clave);
        if (hashGuardado.equals(hashIngresado)) {
            claveMaestra = clave;
            return true;
        }
        return false;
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

        // Guardamos cada linea clave=valor en un mapa
        Map<String, String> datos = new HashMap<>();
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            int igual = linea.indexOf('=');   // el primer '=', porque el Base64 puede terminar en '='
            String clave = linea.substring(0, igual);
            String valor = linea.substring(igual + 1);
            datos.put(clave, valor);
        }

        String nombre = datos.get("nombre");
        String hashNombre = datos.get("hashNombre");
        String contenido = datos.get("contenidoCifrado");

        if (datos.get("tipo").equals("CREDENCIAL")) {
            return new Credencial(id, nombre, hashNombre, contenido, datos.get("usuario"), datos.get("servicio"));
        } else {
            return new NotaTexto(id, nombre, hashNombre, contenido, datos.get("categoria"));
        }
    }

    public List<Secreto> listar() throws IOException {
        List<Secreto> secretos = new ArrayList<>();
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpetaSecretos)) {
            for (Path archivo : archivos) {
                String id = archivo.getFileName().toString().replace(".txt", "");
                secretos.add(leer(id));
            }
        }
        return secretos;
    }

    // ----- Busquedas (sobrecarga: mismo nombre, distinto parametro) -----

    // Compara hashes: no descifra nada
    public List<Secreto> buscar(String nombre) throws IOException {
        String hashBuscado = Secreto.calcularHashNombre(nombre);
        List<Secreto> encontrados = new ArrayList<>();
        for (Secreto secreto : listar()) {
            if (secreto.getHashNombre().equals(hashBuscado)) {
                encontrados.add(secreto);
            }
        }
        return encontrados;
    }

    public List<Secreto> buscar(Tipo tipo) throws IOException {
        List<Secreto> encontrados = new ArrayList<>();
        for (Secreto secreto : listar()) {
            if (tipoDe(secreto) == tipo) {
                encontrados.add(secreto);
            }
        }
        return encontrados;
    }

    // ----- Auxiliares -----

    private Path archivoDe(String id) {
        return carpetaSecretos.resolve(id + ".txt");
    }

    public Tipo tipoDe(Secreto secreto) {
        if (secreto instanceof Credencial) {
            return Tipo.CREDENCIAL;
        } else {
            return Tipo.NOTA;
        }
    }

    private void guardar(Secreto secreto) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add("id=" + secreto.getId());
        lineas.add("tipo=" + tipoDe(secreto));
        lineas.add("nombre=" + secreto.getNombre());
        lineas.add("hashNombre=" + secreto.getHashNombre());
        lineas.add("contenidoCifrado=" + secreto.getContenidoCifrado());

        if (secreto instanceof Credencial) {
            Credencial credencial = (Credencial) secreto;
            lineas.add("usuario=" + credencial.getUsuario());
            lineas.add("servicio=" + credencial.getServicio());
        } else {
            NotaTexto nota = (NotaTexto) secreto;
            lineas.add("categoria=" + nota.getCategoria());
        }

        Files.write(archivoDe(secreto.getId()), lineas, StandardCharsets.UTF_8);
    }
}
