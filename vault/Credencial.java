package vault;

// Credencial ES UN Secreto (hereda todo de Secreto) y agrega usuario y servicio.
// Ejemplo: servicio = "Gmail", usuario = "lara123", contenido = la contraseña.
public class Credencial extends Secreto {

    // Atributos private: solo esta clase los puede tocar directamente y son extra de los atributos de Secreto
    private String usuario;
    private String servicio;

    // Constructor para una credencial NUEVA (el que usa Main).
    // El id y el hashNombre los calcula Secreto.
    public Credencial(String nombre, String usuario, String servicio, String contenidoCifrado) {
        super(nombre, contenidoCifrado);
        setUsuario(usuario);
        setServicio(servicio);
    }

    // Constructor para RECONSTRUIR una credencial leida del archivo
    public Credencial(String id, String nombre, String hashNombre, String contenidoCifrado,
                      String usuario, String servicio) {
        // super sirve para llamar al constructor de la clase padre (Secreto) y pasarle los parametros que necesita
        super(id, nombre, hashNombre, contenidoCifrado);
        //set sirve para validar y guardar el usuario y servicio de esta clase (Credencial)
        setUsuario(usuario);
        setServicio(servicio);
    }

    // Getters o "obtenedores": permiten leer los atributos private desde afuera de la clases
    public final String getUsuario() {
        return usuario;
    }

    public final String getServicio() {
        return servicio;
    }

    // Setters O "asignadores": permiten cambiar los atributos private desde afuera de la clase)
    public final void setUsuario(String usuario) {
        if (usuario == null || usuario.isBlank()) {
            throw new IllegalArgumentException("El usuario no puede estar vacio");
        }
        this.usuario = usuario;
    }

    public final void setServicio(String servicio) {
        if (servicio == null || servicio.isBlank()) {
            throw new IllegalArgumentException("El servicio no puede estar vacio");
        }
        this.servicio = servicio;
    }

    // @Override indica que este metodo reemplaza al metodo mostrarDetalle de la clase padre (Secreto)
    @Override
    public void mostrarDetalle(String contenidoPlano) {
        System.out.println("----- CREDENCIAL -----");
        System.out.println("ID:         " + getId());
        System.out.println("Nombre:     " + getNombre());
        System.out.println("Servicio:   " + servicio);
        System.out.println("Usuario:    " + usuario);
        System.out.println("Contrasena: " + contenidoPlano);
        System.out.println("----------------------");
    }
}
