package vault;

import java.io.IOException; // error al leer o escribir archivos
import java.util.Scanner;   // para leer lo que el usuario escribe en la consola

public class Main {

    // static: los comparten todos los metodos de Main, asi no hay que pasarlos como parametro
    private static final Scanner scanner = new Scanner(System.in);
    private static GestorBoveda gestor;

    public static void main(String[] args) throws IOException {
        System.out.println("===== SECURE VAULT =====");
        gestor = new GestorBoveda(new CifradorXor());

        // Si ya existe maestro.hash pedimos la clave; si no, creamos la boveda
        if (gestor.existeBoveda()) {
            while (!gestor.login(pedir("Escribe tu clave maestra: "))) {
                System.out.println("Clave incorrecta.");
            }
        } else {
            while (!gestor.existeBoveda()) {
                try {
                    gestor.crearBoveda(pedir("Crea una clave maestra (min. 4 caracteres): "));
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        }
        System.out.println("Boveda abierta.");

        // Mientras la opcion sea diferente de 9 el menu se repite.
        // La opcion se lee como texto: si escriben letras no truena como con nextInt()
        String opcion = "";
        while (!opcion.equals("9")) {
            System.out.print("""

                    ===== MENU PRINCIPAL =====
                    1. Crear secreto
                    2. Listar secretos
                    3. Ver secreto por ID
                    4. Modificar secreto
                    5. Eliminar secreto
                    6. Buscar por nombre
                    7. Buscar por tipo
                    8. Cambiar clave maestra
                    9. Salir
                    Elige una opcion:\s""");
            opcion = scanner.nextLine().trim();

            // try/catch: si algo falla se muestra el error y el menu sigue (no se cae)
            try {
                switch (opcion) {
                    case "1" -> crearSecreto();
                    case "2" -> imprimir(gestor.listar());
                    case "3" -> verSecreto();
                    case "4" -> modificarSecreto();
                    case "5" -> System.out.println(gestor.eliminar(pedir("ID a eliminar: "))
                            ? "Secreto eliminado." : "No existe un secreto con ese ID.");
                    case "6" -> imprimir(gestor.buscar(pedir("Nombre a buscar: ")));  // buscar(String)
                    case "7" -> imprimir(gestor.buscar(pedirTipo()));                 // buscar(Tipo)
                    case "8" -> {
                        gestor.cambiarClaveMaestra(pedir("Clave actual: "), pedir("Clave nueva: "));
                        System.out.println("Clave cambiada. Todos los secretos se volvieron a cifrar.");
                    }
                    case "9" -> System.out.println("Adios.");
                    default -> System.out.println("Opcion no valida, elige del 1 al 9.");
                }
            } catch (IllegalArgumentException | IOException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        scanner.close();
    }

    // El contenido se cifra ANTES de guardarlo en el objeto
    private static void crearSecreto() throws IOException {
        GestorBoveda.Tipo tipo = pedirTipo();
        String nombre = pedir("Nombre: ");
        Secreto secreto;
        if (tipo == GestorBoveda.Tipo.CREDENCIAL) {
            String usuario = pedir("Usuario: ");
            String servicio = pedir("Servicio: ");
            secreto = new Credencial(nombre, usuario, servicio, gestor.cifrar(pedir("Contrasena: ")));
        } else {
            String categoria = pedir("Categoria: ");
            secreto = new NotaTexto(nombre, categoria, gestor.cifrar(pedir("Nota: ")));
        }
        gestor.crear(secreto);
        System.out.println("Secreto guardado con ID " + secreto.getId());
    }

    // Aqui se ve el polimorfismo: cada tipo imprime su propio mostrarDetalle
    private static void verSecreto() throws IOException {
        Secreto secreto = gestor.leer(pedir("ID: "));
        secreto.mostrarDetalle(gestor.descifrarContenido(secreto));
    }

    // Se piden de nuevo todos los campos y se reescribe el mismo archivo
    private static void modificarSecreto() throws IOException {
        Secreto secreto = gestor.leer(pedir("ID a modificar: "));
        gestor.cambiarNombre(secreto, pedir("Nuevo nombre: "));
        if (secreto instanceof Credencial credencial) {
            credencial.setUsuario(pedir("Nuevo usuario: "));
            credencial.setServicio(pedir("Nuevo servicio: "));
            secreto.setContenidoCifrado(gestor.cifrar(pedir("Nueva contrasena: ")));
        } else if (secreto instanceof NotaTexto nota) {
            nota.setCategoria(pedir("Nueva categoria: "));
            secreto.setContenidoCifrado(gestor.cifrar(pedir("Nuevo texto de la nota: ")));
        }
        gestor.modificar(secreto);
        System.out.println("Secreto actualizado.");
    }

    private static GestorBoveda.Tipo pedirTipo() {
        String tipo = pedir("Tipo (1 = Credencial, 2 = Nota): ");
        if (tipo.equals("1")) {
            return GestorBoveda.Tipo.CREDENCIAL;
        }
        if (tipo.equals("2")) {
            return GestorBoveda.Tipo.NOTA;
        }
        throw new IllegalArgumentException("Tipo invalido, escribe 1 o 2");
    }

    // Los campos vacios los rechazan los setters con IllegalArgumentException
    private static String pedir(String mensaje) {
        System.out.print(mensaje);
        return scanner.nextLine().trim();
    }

    // Una linea por secreto, sin descifrar nada
    private static void imprimir(Secreto[] secretos) {
        if (secretos.length == 0) {
            System.out.println("Sin resultados.");
        }
        for (Secreto secreto : secretos) {
            System.out.println(secreto.getId() + "  |  " + secreto.getClass().getSimpleName() + "  |  " + secreto.getNombre());
        }
    }
}
