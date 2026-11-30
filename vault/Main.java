package vault;

import java.io.IOException; // error al leer o escribir archivos
import java.util.Scanner;   // para leer lo que el usuario escribe en la consola

public class Main {

    //String[] args: argumentos de la línea de comandos. No los usamos, pero Java exige que estén.
    public static void main(String[] args) {
        //scanner crea el lector de teclado. System.in es "la entrada estándar", es decir, el teclado. Se crea una sola vez y se reutiliza todo el programa
        Scanner scanner = new Scanner(System.in);

        System.out.println("===== SECURE VAULT =====");

        // 1. Creamos el gestor con el cifrador (crea vault_data/ y secretos/ si no existen)
        // 2. Si ya existe maestro.hash pedimos login; si no, creamos la boveda
        GestorBoveda gestor;
        try {
            gestor = new GestorBoveda(new CifradorXor());
            boolean dentro;
            if (gestor.existeBoveda()) {
                dentro = iniciarSesion(gestor, scanner);
            } else {
                dentro = crearBoveda(gestor, scanner);
            }
            if (!dentro) {
                scanner.close();
                return;
            }
        } catch (IOException e) {
            System.out.println("Error de archivo al abrir la boveda: " + e.getMessage());
            scanner.close();
            return;
        }

        // Mientras la opcion sea diferente de 9 el menu se repite
        int opcion = 0;
        while (opcion != 9) {
            mostrarMenu();
            opcion = leerOpcion(scanner);

            // try/catch: si algo falla, se muestra el error y el menu sigue (no se cae)
            try {
                switch (opcion) {
                    case 1:
                        crearSecreto(gestor, scanner);
                        break;
                    case 2:
                        imprimirResumen(gestor.listar());
                        break;
                    case 3:
                        verPorId(gestor, scanner);
                        break;
                    case 4:
                        modificarSecreto(gestor, scanner);
                        break;
                    case 5:
                        eliminarSecreto(gestor, scanner);
                        break;
                    case 6:
                        buscarPorNombre(gestor, scanner);
                        break;
                    case 7:
                        buscarPorTipo(gestor, scanner);
                        break;
                    case 8:
                        cambiarClaveMaestra(gestor, scanner);
                        break;
                    case 9:
                        System.out.println("Adios.");
                        break;
                    default:
                        System.out.println("Opcion no valida, elige del 1 al 9.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Error de archivo: " + e.getMessage());
            }
        }

        scanner.close();
    }

    // =====================================================================
    // ACCESO A LA BOVEDA
    // =====================================================================

    private static final int INTENTOS_MAXIMOS = 3;

    // Da 3 intentos; devuelve true si la clave fue correcta
    private static boolean iniciarSesion(GestorBoveda gestor, Scanner scanner) throws IOException {
        for (int intento = 1; intento <= INTENTOS_MAXIMOS; intento++) {
            String clave = pedirOpcional(scanner, "Escribe tu clave maestra: ");
            if (gestor.login(clave)) {
                System.out.println("Bienvenido de nuevo.");
                return true;
            }
            System.out.println("Clave incorrecta (" + intento + "/" + INTENTOS_MAXIMOS + ").");
        }
        System.out.println("Demasiados intentos. Adios.");
        return false;
    }

    // Pide la clave dos veces para evitar errores de dedo; devuelve true si se creo
    private static boolean crearBoveda(GestorBoveda gestor, Scanner scanner) throws IOException {
        System.out.println("No hay boveda todavia. Vamos a crear una.");
        while (true) {
            String clave = pedirOpcional(scanner, "Elige una clave maestra (min. 4 caracteres): ");
            String confirmacion = pedirOpcional(scanner, "Repite la clave maestra: ");
            if (!clave.equals(confirmacion)) {
                System.out.println("Las claves no coinciden, intenta de nuevo.");
                continue;
            }
            try {
                gestor.crearBoveda(clave);
                System.out.println("Boveda creada.");
                return true;
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // =====================================================================
    // 8. CAMBIAR CLAVE MAESTRA
    // =====================================================================

    private static void cambiarClaveMaestra(GestorBoveda gestor, Scanner scanner) throws IOException {
        String actual = pedirOpcional(scanner, "Clave actual: ");
        String nueva = pedirOpcional(scanner, "Clave nueva (min. 4 caracteres): ");
        String confirmacion = pedirOpcional(scanner, "Repite la clave nueva: ");
        if (!nueva.equals(confirmacion)) {
            throw new IllegalArgumentException("Las claves nuevas no coinciden");
        }
        gestor.cambiarClaveMaestra(actual, nueva);
        System.out.println("Clave maestra cambiada. Todos los secretos se volvieron a cifrar.");
    }

    // =====================================================================
    // MENU
    // =====================================================================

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

    // Lee la opcion como texto: si escriben "hola" no truena como con nextInt()
    private static int leerOpcion(Scanner scanner) {
        try {
            return Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            return -1; // cae en default: "Opcion no valida"
        }
    }

    // =====================================================================
    // 1. CREAR
    // =====================================================================

    // Pregunta el tipo, pide la informacion y la guarda (tu CrearCredencial original)
    private static void crearSecreto(GestorBoveda gestor, Scanner scanner) throws IOException {
        Secreto secreto = solicitarInformacion(gestor, scanner);
        gestor.crear(secreto);
        System.out.println("Secreto guardado con ID " + secreto.getId());
    }

    // Decide que solicitar segun el tipo elegido
    private static Secreto solicitarInformacion(GestorBoveda gestor, Scanner scanner) {
        GestorBoveda.Tipo tipo = solicitarTipo(scanner);
        if (tipo == GestorBoveda.Tipo.CREDENCIAL) {
            return solicitarInformacionCredencial(scanner, gestor);
        }
        return solicitarInformacionNotaTexto(scanner, gestor);
    }

    // La funcion solicita la informacion necesaria para crear el secreto de
    // tipo Credencial y retorna la instancia. El id y el hashNombre los calcula el constructor.
    private static Credencial solicitarInformacionCredencial(Scanner scanner, GestorBoveda gestor) {
        System.out.println("Registro de la Credencial");
        String nombre = pedirTexto(scanner, "Nombre: ");
        String usuario = pedirTexto(scanner, "Usuario: ");
        String servicio = pedirTexto(scanner, "Servicio: ");
        String contrasenaTextoPlano = pedirTexto(scanner, "Contrasena: ");
        // Antes de guardar la contrasena en la instancia correspondiente se cifra para que se guarde cifrada
        return new Credencial(nombre, usuario, servicio, gestor.cifrar(contrasenaTextoPlano));
    }

    // La funcion solicita la informacion necesaria para crear el secreto de
    // tipo NotaTexto y retorna la instancia. El id y el hashNombre los calcula el constructor.
    private static NotaTexto solicitarInformacionNotaTexto(Scanner scanner, GestorBoveda gestor) {
        System.out.println("Registro de la Nota de Texto");
        String nombre = pedirTexto(scanner, "Nombre: ");
        String categoria = pedirTexto(scanner, "Categoria: ");
        String notaTextoPlano = pedirTexto(scanner, "Nota: ");
        // Antes de guardar la nota en la instancia correspondiente se cifra para que se guarde cifrada
        return new NotaTexto(nombre, categoria, gestor.cifrar(notaTextoPlano));
    }

    // =====================================================================
    // 3. VER POR ID (aqui se ve el polimorfismo de mostrarDetalle)
    // =====================================================================

    private static void verPorId(GestorBoveda gestor, Scanner scanner) throws IOException {
        Secreto secreto = gestor.leer(pedirTexto(scanner, "ID: "));
        secreto.mostrarDetalle(gestor.descifrarContenido(secreto));
    }

    // =====================================================================
    // 4. MODIFICAR
    // =====================================================================

    private static void modificarSecreto(GestorBoveda gestor, Scanner scanner) throws IOException {
        // Si el ID no existe, leer lanza excepcion antes de pedir datos
        Secreto secreto = gestor.leer(pedirTexto(scanner, "ID a modificar: "));
        System.out.println("Deja vacio (Enter) lo que NO quieras cambiar.");

        solicitarCambioNombre(gestor, secreto, scanner);
        if (secreto instanceof Credencial credencial) {
            solicitarCambiosCredencial(gestor, credencial, scanner);
        } else {
            solicitarCambiosNota(gestor, (NotaTexto) secreto, scanner);
        }

        gestor.modificar(secreto);
        System.out.println("Secreto " + secreto.getId() + " actualizado.");
    }

    private static void solicitarCambioNombre(GestorBoveda gestor, Secreto secreto, Scanner scanner) {
        String nombre = pedirOpcional(scanner, "Nombre [" + secreto.getNombre() + "]: ");
        if (!nombre.isEmpty()) {
            gestor.cambiarNombre(secreto, nombre);
        }
    }

    private static void solicitarCambiosCredencial(GestorBoveda gestor, Credencial credencial, Scanner scanner) {
        String usuario = pedirOpcional(scanner, "Usuario [" + credencial.getUsuario() + "]: ");
        if (!usuario.isEmpty()) {
            credencial.setUsuario(usuario);
        }
        String servicio = pedirOpcional(scanner, "Servicio [" + credencial.getServicio() + "]: ");
        if (!servicio.isEmpty()) {
            credencial.setServicio(servicio);
        }
        String contrasena = pedirOpcional(scanner, "Nueva contrasena: ");
        if (!contrasena.isEmpty()) {
            gestor.cambiarContenido(credencial, contrasena);
        }
    }

    private static void solicitarCambiosNota(GestorBoveda gestor, NotaTexto nota, Scanner scanner) {
        String categoria = pedirOpcional(scanner, "Categoria [" + nota.getCategoria() + "]: ");
        if (!categoria.isEmpty()) {
            nota.setCategoria(categoria);
        }
        String texto = pedirOpcional(scanner, "Nuevo texto de la nota: ");
        if (!texto.isEmpty()) {
            gestor.cambiarContenido(nota, texto);
        }
    }

    // =====================================================================
    // 5. ELIMINAR
    // =====================================================================

    private static void eliminarSecreto(GestorBoveda gestor, Scanner scanner) throws IOException {
        String id = pedirTexto(scanner, "ID a eliminar: ");
        if (!confirmar(scanner, "Seguro que quieres eliminar " + id + "? (s/n): ")) {
            System.out.println("Cancelado.");
            return;
        }
        if (gestor.eliminar(id)) {
            System.out.println("Secreto eliminado.");
        } else {
            System.out.println("No existia un secreto con ese ID.");
        }
    }

    // =====================================================================
    // 6 y 7. BUSCAR (aqui se demuestra la sobrecarga en consola)
    // =====================================================================

    private static void buscarPorNombre(GestorBoveda gestor, Scanner scanner) throws IOException {
        String nombre = pedirTexto(scanner, "Nombre a buscar: ");
        imprimirResumen(gestor.buscar(nombre));   // -> buscar(String)
    }

    private static void buscarPorTipo(GestorBoveda gestor, Scanner scanner) throws IOException {
        GestorBoveda.Tipo tipo = solicitarTipo(scanner);
        imprimirResumen(gestor.buscar(tipo));     // -> buscar(Tipo)
    }

    // =====================================================================
    // AUXILIARES DE CONSOLA
    // =====================================================================

    // Pregunta 1 o 2 y lo convierte en el enum Tipo
    private static GestorBoveda.Tipo solicitarTipo(Scanner scanner) {
        String opcion = pedirTexto(scanner, "Tipo (1 = Credencial, 2 = Nota): ");
        if (opcion.equals("1")) {
            return GestorBoveda.Tipo.CREDENCIAL;
        }
        if (opcion.equals("2")) {
            return GestorBoveda.Tipo.NOTA;
        }
        throw new IllegalArgumentException("Tipo invalido, escribe 1 o 2");
    }

    // Pide un dato obligatorio: si viene vacio lanza excepcion
    private static String pedirTexto(Scanner scanner, String mensaje) {
        String valor = pedirOpcional(scanner, mensaje);
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("El campo no puede estar vacio");
        }
        return valor;
    }

    // Pide un dato que puede quedar vacio (se usa al modificar)
    private static String pedirOpcional(Scanner scanner, String mensaje) {
        System.out.print(mensaje);
        return scanner.nextLine().trim();
    }

    private static boolean confirmar(Scanner scanner, String mensaje) {
        return pedirOpcional(scanner, mensaje).equalsIgnoreCase("s");
    }

    // Imprime una linea por secreto: ID | TIPO | nombre
    private static void imprimirResumen(Secreto[] secretos) {
        if (secretos.length == 0) {
            System.out.println("Sin resultados.");
            return;
        }
        for (Secreto secreto : secretos) {
            System.out.println(secreto.getId() + "  |  " + tipoTexto(secreto) + "  |  " + secreto.getNombre());
        }
    }

    private static String tipoTexto(Secreto secreto) {
        if (secreto instanceof Credencial) {
            return "CREDENCIAL";
        }
        return "NOTA";
    }
}
