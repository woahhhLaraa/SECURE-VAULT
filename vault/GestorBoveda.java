package vault;

import java.io.IOException;
//Para manejar alertas de excepciones
import java.nio.charset.StandardCharsets;
//Para leer y escribir los archivos en UTF-8
import java.nio.file.Files;
//Ejecuta las acciones sobre las rutas o carpetas
import java.nio.file.Path;
//Representa la dirección de la ruta o carpeta
import java.util.ArrayList;
import java.util.List;


public class GestorBoveda {

    public enum Tipo {
        CREDENCIAL, NOTA
    }

    //definimos las rutas sobre las cuales se va a almacenar el GestorBoveda
    private final Path carpetaDatos = Path.of("vault_data");
    private final Path carpetaSecretos = carpetaDatos.resolve("secretos");
    private final Path archivoMaestro = carpetaDatos.resolve("maestro.hash");

    // El gestor depende de la interfaz, no de CifradorXor directamente
    private final Cifrable cifrador;

    // La clave solo vive en memoria mientras el programa corre; en disco solo va su hash
    private String claveMaestra;

    public GestorBoveda(Cifrable cifrador) throws IOException {
        this.cifrador = cifrador;
        Files.createDirectories(carpetaSecretos);
    }

    // =====================================================================
    // CLAVE MAESTRA
    // =====================================================================

    public boolean existeBoveda() {
        return Files.exists(archivoMaestro);
    }

    public void crearBoveda(String claveMaestra) throws IOException {
        validarClave(claveMaestra);
        Files.writeString(archivoMaestro, Hasheador.hasheador(claveMaestra));
        this.claveMaestra = claveMaestra;
    }

    public boolean login(String claveIngresada) throws IOException {
        if (claveIngresada == null || !existeBoveda()) {
            return false;
        }
        String hashGuardado = Files.readString(archivoMaestro).trim();
        String hashIngresado = Hasheador.hasheador(claveIngresada);
        if (hashGuardado.equals(hashIngresado)) {
            this.claveMaestra = claveIngresada;
            return true;
        }
        return false;
    }

    // Recifrado: cada secreto se descifra con la clave vieja y se vuelve a cifrar con la nueva
    public void cambiarClaveMaestra(String claveActual, String claveNueva) throws IOException {
        if (!login(claveActual)) {
            throw new IllegalArgumentException("La clave actual es incorrecta");
        }
        validarClave(claveNueva);

        for (Secreto secreto : listar()) {
            String textoPlano = cifrador.descifrar(secreto.getContenidoCifrado(), claveActual);
            secreto.setContenidoCifrado(cifrador.cifrar(textoPlano, claveNueva));
            guardar(secreto);
        }
        crearBoveda(claveNueva);
    }

    private void validarClave(String clave) {
        if (clave == null || clave.length() < 4) {
            throw new IllegalArgumentException("La clave maestra debe tener al menos 4 caracteres");
        }
    }

    // =====================================================================
    // CIFRADO DEL CONTENIDO (con la clave de la sesion)
    // =====================================================================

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

    // =====================================================================
    // CRUD: cada secreto es un archivo S-<timestamp>.txt con lineas clave=valor
    // =====================================================================

    public void crear(Secreto secreto) throws IOException {
        guardar(secreto);
    }

    public Secreto leer(String id) throws IOException {
        Path archivo = archivoDe(id);
        if (!Files.exists(archivo)) {
            throw new IllegalArgumentException("No existe un secreto con ID " + id);
        }

        // Pasamos las lineas clave=valor a variables
        String tipo = "", nombre = "", hashNombre = "", contenido = "";
        String usuario = "", servicio = "", categoria = "";
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            // Se parte en el PRIMER '=' porque el Base64 puede terminar en '='
            int igual = linea.indexOf('=');
            String clave = linea.substring(0, igual);
            String valor = linea.substring(igual + 1);
            switch (clave) {
                case "tipo": tipo = valor; break;
                case "nombre": nombre = valor; break;
                case "hashNombre": hashNombre = valor; break;
                case "contenidoCifrado": contenido = valor; break;
                case "usuario": usuario = valor; break;
                case "servicio": servicio = valor; break;
                case "categoria": categoria = valor; break;
            }
        }

        if (tipo.equals("CREDENCIAL")) {
            return new Credencial(id, nombre, hashNombre, contenido, usuario, servicio);
        }
        return new NotaTexto(id, nombre, hashNombre, contenido, categoria);
    }

    public Secreto[] listar() throws IOException {
        List<Secreto> secretos = new ArrayList<>();
        try (var archivos = Files.list(carpetaSecretos)) {
            for (Path archivo : archivos.sorted().toList()) {
                String nombreArchivo = archivo.getFileName().toString();
                if (nombreArchivo.endsWith(".txt")) {
                    secretos.add(leer(nombreArchivo.replace(".txt", "")));
                }
            }
        }
        return secretos.toArray(new Secreto[0]);
    }

    public void modificar(Secreto secreto) throws IOException {
        if (!Files.exists(archivoDe(secreto.getId()))) {
            throw new IllegalArgumentException("No existe un secreto con ID " + secreto.getId());
        }
        guardar(secreto);
    }

    public boolean eliminar(String id) throws IOException {
        return Files.deleteIfExists(archivoDe(id));
    }

    // =====================================================================
    // BUSQUEDAS (sobrecarga: mismo nombre, distinto parametro)
    // =====================================================================

    // Compara hashes: no hace falta descifrar nada para buscar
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

    // =====================================================================
    // AUXILIARES
    // =====================================================================

    private Path archivoDe(String id) {
        return carpetaSecretos.resolve(id + ".txt");
    }

    private Tipo tipoDe(Secreto secreto) {
        if (secreto instanceof Credencial) {
            return Tipo.CREDENCIAL;
        }
        return Tipo.NOTA;
    }

    // Escribe (o reescribe) el archivo del secreto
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
