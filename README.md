# Secure Vault

Programa de consola en Java para guardar contraseñas y notas protegidas con una clave maestra.
Proyecto final de Lenguajes y Paradigmas de Programación.

## Qué hace

- La primera vez pide crear una clave maestra (mínimo 4 caracteres); las siguientes, pide escribirla.
- Guarda dos tipos de secretos: **credenciales** (nombre, servicio, usuario y contraseña) y **notas** (nombre, categoría y texto).
- Menú con 9 opciones: crear, listar, ver por ID, modificar, eliminar, buscar por nombre, buscar por tipo, cambiar la clave maestra y salir.
- Al cambiar la clave maestra, todos los secretos se vuelven a cifrar con la clave nueva.
- Al modificar un secreto, cualquier campo que dejes vacío (solo Enter) se queda como estaba. El nombre, el usuario, el servicio y la categoría muestran su valor actual entre corchetes; la contraseña y el texto de la nota no se muestran.

## Cómo correrlo

Necesitas Java 17 o más nuevo. Desde la carpeta `SECURE-VAULT/`:

```
javac -encoding UTF-8 vault/*.java
java vault.Main
```

## Archivos

| Archivo | Para qué sirve |
|---|---|
| `Secreto.java` | Molde general de un secreto (clase abstracta). |
| `Credencial.java` | Secreto con servicio y usuario. |
| `NotaTexto.java` | Secreto con categoría. |
| `Cifrable.java` | Interfaz: cifrar y descifrar. |
| `CifradorXor.java` | Cifra con XOR usando la clave maestra y guarda el resultado en Base64. |
| `Hasheador.java` | Saca el hash SHA-256 de un texto. |
| `GestorBoveda.java` | Clave maestra, guardar y leer archivos, y búsquedas. |
| `Main.java` | Arranque y menú. |

Todos están en `vault/`.

## Dónde se guardan los datos

El programa crea la carpeta `vault_data/` la primera vez que se corre:

```
vault_data/
├── maestro.hash          solo el SHA-256 de la clave maestra
└── secretos/
    └── S-<timestamp>.txt un archivo por secreto
```

Cada secreto se guarda en líneas `clave=valor`. El contenido (contraseña o texto de la nota) va cifrado y el nombre también se guarda como hash, para poder buscar sin descifrar nada:

```
id=S-1796076568759
tipo=CREDENCIAL
nombre=Gmail
hashNombre=576ba7c2e4abb718...
contenidoCifrado=Ul1dQENTQFHyg1IZ8oM=
usuario=lara123
servicio=Google
```

Para empezar de cero, borra la carpeta `vault_data/`.

## Diagrama de clases

```mermaid
classDiagram
    direction TB

    class Secreto {
        <<abstract>>
        -String id
        -String nombre
        -String hashNombre
        -String contenidoCifrado
        +Secreto(String nombre, String contenidoCifrado)
        +Secreto(String id, String nombre, String hashNombre, String contenidoCifrado)
        +getId() String «final»
        +getNombre() String «final»
        +getHashNombre() String «final»
        +getContenidoCifrado() String «final»
        +setNombre(String) void «final»
        +setHashNombre(String) void «final»
        +setContenidoCifrado(String) void «final»
        +calcularHashNombre(String nombre)$ String
        +mostrarDetalle(String contenidoPlano)* void
    }

    class Credencial {
        -String usuario
        -String servicio
        +Credencial(String nombre, String usuario, String servicio, String contenidoCifrado)
        +Credencial(String id, String nombre, String hashNombre, String contenidoCifrado, String usuario, String servicio)
        +getUsuario() String «final»
        +getServicio() String «final»
        +setUsuario(String) void «final»
        +setServicio(String) void «final»
        +mostrarDetalle(String contenidoPlano) void
    }

    class NotaTexto {
        -String categoria
        +NotaTexto(String nombre, String categoria, String contenidoCifrado)
        +NotaTexto(String id, String nombre, String hashNombre, String contenidoCifrado, String categoria)
        +getCategoria() String «final»
        +setCategoria(String) void «final»
        +mostrarDetalle(String contenidoPlano) void
    }

    class Cifrable {
        <<interface>>
        +cifrar(String textoPlano, String claveMaestra) String
        +descifrar(String textoCifradoBase64, String claveMaestra) String
    }

    class CifradorXor {
        +cifrar(String textoPlano, String claveMaestra) String
        +descifrar(String textoCifradoBase64, String claveMaestra) String
        -xor(byte[] datos, String claveMaestra) byte[]
    }

    class Hasheador {
        +hasheador(String texto)$ String
    }

    class Tipo {
        <<enumeration>>
        CREDENCIAL
        NOTA
    }

    class GestorBoveda {
        -Path carpetaSecretos
        -Path archivoMaestro
        -Cifrable cifrador
        -String claveMaestra
        +GestorBoveda(Cifrable cifrador)
        +existeBoveda() boolean
        +crearBoveda(String clave) void
        +login(String clave) boolean
        +cambiarClaveMaestra(String claveActual, String claveNueva) void
        +cifrar(String textoPlano) String
        +descifrarContenido(Secreto secreto) String
        +cambiarNombre(Secreto secreto, String nombre) void
        +crear(Secreto secreto) void
        +leer(String id) Secreto
        +listar() List~Secreto~
        +modificar(Secreto secreto) void
        +eliminar(String id) boolean
        +buscar(String nombre) List~Secreto~
        +buscar(Tipo tipo) List~Secreto~
        -archivoDe(String id) Path
        +tipoDe(Secreto secreto) Tipo
        -guardar(Secreto secreto) void
    }

    class Main {
        -Scanner scanner$
        -GestorBoveda gestor$
        +main(String[] args)$ void
        -iniciarSesion()$ void
        -crearBoveda()$ void
        -mostrarMenu()$ void
        -crearSecreto()$ void
        -verSecreto()$ void
        -modificarSecreto()$ void
        -modificarCredencial(Credencial credencial)$ void
        -modificarNota(NotaTexto nota)$ void
        -eliminarSecreto()$ void
        -cambiarClaveMaestra()$ void
        -pedirTipo()$ Tipo
        -pedir(String mensaje)$ String
        -imprimir(List~Secreto~ secretos)$ void
    }

    Secreto <|-- Credencial
    Secreto <|-- NotaTexto
    Cifrable <|.. CifradorXor
    GestorBoveda o-- Cifrable : cifrador
    GestorBoveda *-- Tipo : enum interno
    GestorBoveda ..> Secreto : guarda y lee
    GestorBoveda ..> Hasheador : usa
    Secreto ..> Hasheador : usa
    Main --> GestorBoveda : gestor
    Main ..> CifradorXor : crea
```
