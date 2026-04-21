import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;

public class App {

    private static final int PUERTO = 5001;
    private static final String HOST = "localhost";
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Map<String, ClientHandler> CLIENTES = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Uso: java App [servidor|cliente]");
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "servidor" -> iniciarServidor();
            case "cliente" -> iniciarCliente();
            default -> System.out.println("Argumento inválido. Usá 'servidor' o 'cliente'.");
        }
    }

    static void iniciarServidor() {
        try (ServerSocket serverSocket = new ServerSocket(PUERTO)) {
            System.out.println("Servidor iniciado en el puerto " + PUERTO + ".");
            System.out.println("Esperando clientes...");

            while (true) {
                Socket socketCliente = serverSocket.accept();
                System.out.println("[CONEXION] Nueva conexión desde " + socketCliente.getInetAddress());
                new ClientHandler(socketCliente).start();
            }
        } catch (IOException e) {
            System.out.println("Error en el servidor: " + e.getMessage());
        }
    }

    static void iniciarCliente() {
        try (Socket socket = new Socket(HOST, PUERTO);
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Conectado al servidor " + HOST + ":" + PUERTO);
            System.out.print("Elegí tu nombre de usuario: ");
            String nombreSolicitado = scanner.nextLine().trim();
            salida.println(nombreSolicitado);

            Thread receptor = new Thread(() -> {
                try {
                    String respuesta;
                    while ((respuesta = entrada.readLine()) != null) {
                        System.out.println(respuesta);
                    }
                } catch (IOException e) {
                    System.out.println("Se cerró la conexión con el servidor.");
                }
            });
            receptor.setDaemon(true);
            receptor.start();

            while (true) {
                String mensaje = scanner.nextLine();
                salida.println(mensaje);

                if ("SALIR".equalsIgnoreCase(mensaje.trim())) {
                    break;
                }
            }

            System.out.println("Comunicación finalizada.");
        } catch (IOException e) {
            System.out.println("No se pudo conectar al servidor. Iniciá primero con: java App servidor");
        }
    }

    static class ClientHandler extends Thread {
        private final Socket socket;
        private BufferedReader entrada;
        private PrintWriter salida;
        private String nombreUsuario;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                salida = new PrintWriter(socket.getOutputStream(), true);

                String nombreSolicitado = entrada.readLine();
                if (nombreSolicitado == null) {
                    cerrarConexion();
                    return;
                }

                nombreUsuario = registrarNombreUnico(nombreSolicitado);
                salida.println("Bienvenido/a " + nombreUsuario + ".");
                if (!nombreUsuario.equals(nombreSolicitado.trim())) {
                    salida.println("El nombre solicitado ya estaba en uso. Se te asignó: " + nombreUsuario);
                }
                salida.println(menuAyuda());

                log(nombreUsuario + " quedó conectado.");
                broadcastSistema(nombreUsuario + " se unió al chat.", nombreUsuario);

                String mensaje;
                while ((mensaje = entrada.readLine()) != null) {
                    mensaje = mensaje.trim();
                    if (mensaje.isEmpty()) {
                        salida.println("[SERVIDOR] El mensaje está vacío.");
                        continue;
                    }

                    log(nombreUsuario + " -> " + mensaje);

                    if ("SALIR".equalsIgnoreCase(mensaje)) {
                        salida.println("[SERVIDOR] Desconectado. ¡Nos vemos!");
                        break;
                    }

                    procesarComando(mensaje);
                }
            } catch (IOException e) {
                log("Conexión cerrada con " + nombreUsuario + ": " + e.getMessage());
            } finally {
                desconectarCliente();
            }
        }

        private void procesarComando(String mensaje) {
            String mensajeMayus = mensaje.toUpperCase(Locale.ROOT);

            if ("*HELP".equals(mensajeMayus)) {
                salida.println(menuAyuda());
                return;
            }

            if ("*TIME".equals(mensajeMayus) || "*DATE".equals(mensajeMayus)) {
                salida.println("[SERVIDOR] Fecha y hora: " + ahora());
                return;
            }

            if ("*LIST".equals(mensajeMayus)) {
                salida.println("[SERVIDOR] Conectados: " + listarClientes());
                return;
            }

            if (mensajeMayus.startsWith("*RESOLVE ")) {
                String expresion = mensaje.substring(9).replace("\"", "").trim();
                try {
                    double resultado = evaluarMatematica(expresion);
                    salida.println("[SERVIDOR] Resultado: " + resultado);
                } catch (RuntimeException e) {
                    salida.println("[SERVIDOR] Error al resolver la expresión: " + e.getMessage());
                }
                return;
            }

            if (mensajeMayus.startsWith("*ALL ")) {
                String contenido = limpiarTextoMensaje(mensaje.substring(5));
                if (contenido.isEmpty()) {
                    salida.println("[SERVIDOR] Debés escribir un mensaje para enviar a todos.");
                    return;
                }

                broadcastUsuario(nombreUsuario, contenido);
                salida.println("[SERVIDOR] Mensaje enviado a todos los clientes.");
                return;
            }

            if (mensaje.startsWith("*")) {
                enviarPrivado(mensaje);
                return;
            }

            salida.println("[SERVIDOR] Comando no reconocido. Usá *HELP para ver las opciones.");
        }

        private void enviarPrivado(String mensaje) {
            int primerEspacio = mensaje.indexOf(' ');
            if (primerEspacio <= 1) {
                salida.println("[SERVIDOR] Formato inválido. Usá *usuario mensaje");
                return;
            }

            String destinatario = mensaje.substring(1, primerEspacio).trim();
            String contenido = limpiarTextoMensaje(mensaje.substring(primerEspacio + 1));

            if (contenido.isEmpty()) {
                salida.println("[SERVIDOR] Debés escribir un mensaje para enviar.");
                return;
            }

            ClientHandler clienteDestino = buscarCliente(destinatario);
            if (clienteDestino == null) {
                salida.println("[SERVIDOR] El usuario '" + destinatario + "' no existe o no está conectado.");
                return;
            }

            if (clienteDestino == this) {
                salida.println("[SERVIDOR] No hace falta enviarte un mensaje a vos mismo.");
                return;
            }

            clienteDestino.salida.println("[PRIVADO de " + nombreUsuario + "] " + contenido);
            salida.println("[SERVIDOR] Mensaje privado enviado a " + clienteDestino.nombreUsuario + ".");
        }

        private void desconectarCliente() {
            if (nombreUsuario != null) {
                CLIENTES.remove(nombreUsuario.toLowerCase(Locale.ROOT), this);
                log(nombreUsuario + " se desconectó.");
                broadcastSistema(nombreUsuario + " salió del chat.", nombreUsuario);
            }
            cerrarConexion();
        }

        private String registrarNombreUnico(String nombreSolicitado) {
            String base = nombreSolicitado == null ? "" : nombreSolicitado.trim();
            if (base.isEmpty()) {
                base = "Cliente";
            }
            base = base.replaceAll("\\s+", "_");

            String candidato = base;
            int sufijo = 2;
            while (CLIENTES.putIfAbsent(candidato.toLowerCase(Locale.ROOT), this) != null) {
                candidato = base + sufijo;
                sufijo++;
            }
            return candidato;
        }

        private void cerrarConexion() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void broadcastUsuario(String remitente, String mensaje) {
        for (ClientHandler cliente : CLIENTES.values()) {
            if (!cliente.nombreUsuario.equals(remitente)) {
                cliente.salida.println("[MENSAJE de " + remitente + "] " + mensaje);
            }
        }
    }

    private static void broadcastSistema(String mensaje, String excluirUsuario) {
        for (ClientHandler cliente : CLIENTES.values()) {
            if (!cliente.nombreUsuario.equals(excluirUsuario)) {
                cliente.salida.println("[SISTEMA] " + mensaje);
            }
        }
    }

    private static ClientHandler buscarCliente(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return null;
        }
        return CLIENTES.get(nombre.trim().toLowerCase(Locale.ROOT));
    }

    private static String listarClientes() {
        List<String> nombres = new ArrayList<>();
        for (ClientHandler cliente : CLIENTES.values()) {
            nombres.add(cliente.nombreUsuario);
        }
        nombres.sort(String::compareToIgnoreCase);
        return String.join(", ", nombres);
    }

    private static String menuAyuda() {
        return """
                [SERVIDOR] Comandos disponibles:
                *HELP                 -> muestra esta ayuda
                *TIME o *DATE         -> consulta fecha y hora
                *RESOLVE "2+2*5"      -> resuelve una expresión matemática
                *LIST                 -> lista clientes conectados
                *ALL "hola a todos"   -> envía mensaje a todos
                *usuario "hola"       -> envía mensaje privado
                SALIR                 -> cierra la conexión
                """;
    }

    private static String limpiarTextoMensaje(String texto) {
        return texto == null ? "" : texto.replace("\"", "").trim();
    }

    private static String ahora() {
        return LocalDateTime.now().format(FORMATO_FECHA);
    }

    private static void log(String mensaje) {
        System.out.println("[LOG " + ahora() + "] " + mensaje);
    }

    public static double evaluarMatematica(final String str) {
        return new Object() {
            int pos = -1;
            int ch;

            void nextChar() {
                ch = (++pos < str.length()) ? str.charAt(pos) : -1;
            }

            boolean eat(int charToEat) {
                while (ch == ' ') {
                    nextChar();
                }
                if (ch == charToEat) {
                    nextChar();
                    return true;
                }
                return false;
            }

            double parse() {
                nextChar();
                double x = parseExpression();
                if (pos < str.length()) {
                    throw new RuntimeException("Inesperado: " + (char) ch);
                }
                return x;
            }

            double parseExpression() {
                double x = parseTerm();
                for (;;) {
                    if (eat('+')) {
                        x += parseTerm();
                    } else if (eat('-')) {
                        x -= parseTerm();
                    } else {
                        return x;
                    }
                }
            }

            double parseTerm() {
                double x = parseFactor();
                for (;;) {
                    if (eat('*')) {
                        x *= parseFactor();
                    } else if (eat('/')) {
                        x /= parseFactor();
                    } else {
                        return x;
                    }
                }
            }

            double parseFactor() {
                if (eat('+')) {
                    return parseFactor();
                }
                if (eat('-')) {
                    return -parseFactor();
                }

                double x;
                int startPos = this.pos;
                if (eat('(')) {
                    x = parseExpression();
                    if (!eat(')')) {
                        throw new RuntimeException("Falta cerrar paréntesis");
                    }
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') {
                        nextChar();
                    }
                    x = Double.parseDouble(str.substring(startPos, this.pos));
                } else {
                    throw new RuntimeException("Inesperado: " + (char) ch);
                }
                return x;
            }
        }.parse();
    }
}
