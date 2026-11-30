package vault;

// NotaTexto ES UN Secreto y agrega una categoria.
// Ejemplo: categoria = "Escuela", contenido = el texto de la nota.
public class NotaTexto extends Secreto {

    private String categoria;

    // Constructor para una nota NUEVA (el que usa solicitarInformacionNotaTexto).
    // El id y el hashNombre los calcula Secreto.
    public NotaTexto(String nombre, String categoria, String contenidoCifrado) {
        super(nombre, contenidoCifrado);
        setCategoria(categoria);
    }

    // Constructor para RECONSTRUIR una nota leida del archivo
    public NotaTexto(String id, String nombre, String hashNombre, String contenidoCifrado,
                     String categoria) {
                        
        // super sirve para llamar al constructor de la clase padre (Secreto) y pasarle los parametros que necesita
        super(id, nombre, hashNombre, contenidoCifrado);
        setCategoria(categoria);
    }

    public final String getCategoria() {
        return categoria;
    }

    public final void setCategoria(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException("La categoria no puede estar vacia");
        }
        this.categoria = categoria;
    }

    @Override
    public void mostrarDetalle(String contenidoPlano) {
        System.out.println("----- NOTA -----");
        System.out.println("ID:        " + getId());
        System.out.println("Nombre:    " + getNombre());
        System.out.println("Categoria: " + categoria);
        System.out.println("Nota:      " + contenidoPlano);
        System.out.println("----------------");
    }
}
