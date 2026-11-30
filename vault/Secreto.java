package vault;

// Clase abstracta: es el "molde" general de cualquier secreto.
// No se puede hacer new Secreto(), solo new Credencial() o new NotaTexto().
public abstract class Secreto {

    // Atributos private: solo esta clase los puede tocar directamente
    private String id;
    private String nombre;
    private String hashNombre;
    private String contenidoCifrado;

    // Ultimo id entregado. static = es compartido por TODOS los secretos, no uno por objeto
    private static long ultimoId = 0;

    // Constructor para un secreto NUEVO: el usuario solo da nombre y contenido.
    // El id y el hashNombre se calculan aqui, no se le piden al usuario.
    public Secreto(String nombre, String contenidoCifrado) {
        // this(...) llama al otro constructor (sobrecarga de constructores)
        this(generarId(), nombre, calcularHashNombre(nombre), contenidoCifrado);
    }

    // Constructor para RECONSTRUIR un secreto que ya existe en disco (id y hash ya vienen del archivo)
    // Lo usan las clases hijas con super([parametros extras])
    public Secreto(String id, String nombre, String hashNombre, String contenidoCifrado) {
        // si id es null o esta vacio, lanzamos una excepcion IllegalArgumentException
        if (id == null || id.isBlank()) {
            // Lanzamos una excepcion porque el id no puede estar vacio
            throw new IllegalArgumentException("El id no puede estar vacio");
        }
        // esta parte se ejecuta si el id es valido: lo guardamos en el atributo
        //this sirve para referirnos al atributo de la clase, no a la variable local del constructor
        this.id = id;
        //set sirve para validar y guardar el nombre, hashNombre y contenidoCifrado
        setNombre(nombre);
        setHashNombre(hashNombre);
        setContenidoCifrado(contenidoCifrado);
    }

    // Getters o "obtenedores": permiten leer los atributos private desde afuera de la clasex
    public final String getId() {
        return id;
    }

    public final String getNombre() {
        return nombre;
    }

    public final String getHashNombre() {
        return hashNombre;
    }

    public final String getContenidoCifrado() {
        return contenidoCifrado;
    }

    // Setters O "asignadores": permiten cambiar los atributos private desde afuera de la clase)
    public final void setNombre(String nombre) {
        // Validamos que el nombre no sea null ni vacio
        if (nombre == null || nombre.isBlank()) {
            // Lanzamos una excepcion porque el nombre no puede estar vacio
            throw new IllegalArgumentException("El nombre no puede estar vacio");
        }
        // Si el nombre es valido, lo guardamos en el atributo
        this.nombre = nombre;
    }

    public final void setHashNombre(String hashNombre) {
        if (hashNombre == null || hashNombre.isBlank()) {
            throw new IllegalArgumentException("El hash del nombre no puede estar vacio");
        }
        this.hashNombre = hashNombre;
    }

    public final void setContenidoCifrado(String contenidoCifrado) {
        if (contenidoCifrado == null || contenidoCifrado.isBlank()) {
            throw new IllegalArgumentException("El contenido cifrado no puede estar vacio");
        }
        this.contenidoCifrado = contenidoCifrado;
    }

    // Id incremental con formato S-<timestamp> (lo pide el PDF).
    // Si dos secretos se crean en el mismo milisegundo, el segundo toma el siguiente numero.
    // Entre ejecuciones tambien crece, porque el reloj siempre avanza.
    private static long siguienteNumero() {
        long ahora = System.currentTimeMillis();
        if (ahora <= ultimoId) {
            ahora = ultimoId + 1;
        }
        ultimoId = ahora;
        return ahora;
    }

    private static String generarId() {
        return "S-" + siguienteNumero();
    }

    // SHA-256 del nombre. Se normaliza para que "Gmail " y "gmail" den el mismo hash.
    // Es public porque buscar(String nombre) en GestorBoveda debe calcularlo IGUAL.
    public static String calcularHashNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre no puede estar vacio");
        }
        return Hasheador.hasheador(nombre.trim().toLowerCase());
    }

    // Metodo abstracto: no tiene cuerpo aqui.
    // Cada clase hija lo escribe a su manera con @Override.
    public abstract void mostrarDetalle(String contenidoPlano);
}
