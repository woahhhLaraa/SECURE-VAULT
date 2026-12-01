package vault;

import java.io.IOException; // error al leer o escribir archivos
import java.util.List;
import java.util.Scanner;   // para leer lo que el usuario escribe en la consola

public class Main {

    // static: los usan todos los metodos de Main, asi no hay que pasarlos como parametro
    private static Scanner scanner = new Scanner(System.in);
    private static GestorBoveda gestor;

    public static void main(String[] args) throws IOException {
        System.out.println("===== SECURE VAULT =====");
        gestor = new GestorBoveda(new CifradorXor());

        // Si ya existe maestro.hash pedimos la clave; si no, creamos la boveda
        if (gestor.existeBoveda()) {
            iniciarSesion();
        } else {
            crearBoveda();
        }

        // Mientras la opcion sea diferente de 9 el menu se repite.
        // La opcion se lee como texto: si escriben letras no truena como con nextInt()
        String opcion = "";
        while (!opcion.equals("9")) {
            mostrarMenu();
            opcion = scanner.nextLine().trim();

            // try/catch: si algo falla se muestra el error y el menu sigue (no se cae)
            try {
                switch (opcion) {
                    case "1":
                        crearSecreto();
                        break;
                    case "2":
                        imprimir(gestor.listar());
                        break;
                    case "3":
                        verSecreto();
                        break;
                    case "4":
                        modificarSecreto();
                        break;
                    case "5":
                        eliminarSecreto();
                        break;
                    case "6":
                        String nombre = pedir("Nombre a buscar: ");
                        imprimir(gestor.buscar(nombre));      // buscar(String)
                        break;
                    case "7":
                        GestorBoveda.Tipo tipo = pedirTipo();
                        imprimir(gestor.buscar(tipo));        // buscar(Tipo)
                        break;
                    case "8":
                        cambiarClaveMaestra();
                        break;
                    case "9":
                        System.out.println("Adios.");
                        break;
                    default:
                        System.out.println("Opcion no valida, elige del 1 al 9.");
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Error de archivo: " + e.getMessage());
            }
        }
        scanner.close();
    }

    private static void iniciarSesion() throws IOException {
        String clave = pedir("Escribe tu clave maestra: ");
        while (!gestor.login(clave)) {
            System.out.println("Clave incorrecta.");
            clave = pedir("Escribe tu clave maestra: ");
        }
        System.out.println("Bienvenido de nuevo.");
    }

    private static void crearBoveda() throws IOException {
        System.out.println("No hay boveda todavia. Vamos a crear una.");
        boolean creada = false;
        while (!creada) {
            try {
                gestor.crearBoveda(pedir("Elige una clave maestra (min. 4 caracteres): "));
                creada = true;
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        System.out.println("Boveda creada.");
    }

    private static void mostrarMenu() {
        System.out.println();
        System.out.println("===== MENU PRINCIPAL =====");
        System.out.println("1. Crear secreto");
        System.out.println("2. Listar secretos");
        System.out.println("3. Ver secreto por ID");
        System.out.println("4. Modificar secreto");
        System.out.println("5. Eliminar secreto");
        System.out.println("6. Buscar por nombre");
        System.out.println("7. Buscar por tipo");
        System.out.println("8. Cambiar clave maestra");
        System.out.println("9. Salir");
        System.out.print("Elige una opcion: ");
    }

    // El contenido se cifra ANTES de guardarlo en el objeto
    private static void crearSecreto() throws IOException {
        GestorBoveda.Tipo tipo = pedirTipo();
        String nombre = pedir("Nombre: ");
        Secreto secreto;

        if (tipo == GestorBoveda.Tipo.CREDENCIAL) {
            String usuario = pedir("Usuario: ");
            String servicio = pedir("Servicio: ");
            String contrasena = pedir("Contrasena: ");
            secreto = new Credencial(nombre, usuario, servicio, gestor.cifrar(contrasena));
        } else {
            String categoria = pedir("Categoria: ");
            String texto = pedir("Nota: ");
            secreto = new NotaTexto(nombre, categoria, gestor.cifrar(texto));
        }

        gestor.crear(secreto);
        System.out.println("Secreto guardado con ID " + secreto.getId());
    }

    // Aqui se ve el polimorfismo: cada tipo imprime su propio mostrarDetalle
    private static void verSecreto() throws IOException {
        Secreto secreto = gestor.leer(pedir("ID: "));
        String contenido = gestor.descifrarContenido(secreto);
        secreto.mostrarDetalle(contenido);
    }

    // Se piden de nuevo todos los campos y se reescribe el mismo archivo
    private static void modificarSecreto() throws IOException {
        Secreto secreto = gestor.leer(pedir("ID a modificar: "));
        System.out.println("Deja Vacio [presionando Enter], ¡LO QUE NO QUIERAS CAMBIAR!");

        String nombre = pedir("Nuevo nombre [" + secreto.getNombre() + "]: ");
        if (!nombre.isEmpty()) {
            gestor.cambiarNombre(secreto, nombre);
        }

        if (secreto instanceof Credencial) {
            modificarCredencial((Credencial) secreto);
        } else {
            modificarNota((NotaTexto) secreto);
        }

        gestor.modificar(secreto);
        System.out.println("Secreto actualizado.");
    }

    // Campos propios de una credencial
    private static void modificarCredencial(Credencial credencial) {
        String usuario = pedir("Nuevo usuario [" + credencial.getUsuario() + "]: ");
        if (!usuario.isEmpty()) {
            credencial.setUsuario(usuario);
        }

        String servicio = pedir("Nuevo servicio [" + credencial.getServicio() + "]: ");
        if (!servicio.isEmpty()) {
            credencial.setServicio(servicio);
        }

        String contrasena = pedir("Nueva contrasena: ");
        if (!contrasena.isEmpty()) {
            credencial.setContenidoCifrado(gestor.cifrar(contrasena));
        }
    }

    // Campos propios de una nota
    private static void modificarNota(NotaTexto nota) {
        String categoria = pedir("Nueva categoria [" + nota.getCategoria() + "]: ");
        if (!categoria.isEmpty()) {
            nota.setCategoria(categoria);
        }

        String texto = pedir("Nuevo texto de la nota: ");
        if (!texto.isEmpty()) {
            nota.setContenidoCifrado(gestor.cifrar(texto));
        }
    }

    private static void eliminarSecreto() throws IOException {
        String id = pedir("ID a eliminar: ");
        if (gestor.eliminar(id)) {
            System.out.println("Secreto eliminado.");
        } else {
            System.out.println("No existe un secreto con ese ID.");
        }
    }

    private static void cambiarClaveMaestra() throws IOException {
        String actual = pedir("Clave actual: ");
        String nueva = pedir("Clave nueva (min. 4 caracteres): ");
        gestor.cambiarClaveMaestra(actual, nueva);
        System.out.println("Clave cambiada. Todos los secretos se volvieron a cifrar.");
    }

    private static GestorBoveda.Tipo pedirTipo() {
        String tipo = pedir("Tipo (1 = Credencial, 2 = Nota): ");
        if (tipo.equals("1")) {
            return GestorBoveda.Tipo.CREDENCIAL;
        } else if (tipo.equals("2")) {
            return GestorBoveda.Tipo.NOTA;
        } else {
            throw new IllegalArgumentException("Tipo invalido, escribe 1 o 2");
        }
    }

    // Los campos vacios los rechazan los setters con IllegalArgumentException
    private static String pedir(String mensaje) {
        System.out.print(mensaje);
        return scanner.nextLine().trim();
    }

    // Una linea por secreto, sin descifrar nada
    private static void imprimir(List<Secreto> secretos) {
        if (secretos.isEmpty()) {
            System.out.println("Sin resultados.");
        }
        for (Secreto secreto : secretos) {
            System.out.println(secreto.getId() + "  |  " + gestor.tipoDe(secreto) + "  |  " + secreto.getNombre());
        }
    }
}
