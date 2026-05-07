import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class Servidor {

    private static final Map<String, ClientHandler> CLIENTES = new ConcurrentHashMap<>();
    private static final List<String> HISTORIAL_PUBLICO = Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_HISTORIAL = 100;
    private static volatile Consumer<String> logger = System.out::println;

    private Servidor() {
    }

    static void iniciarServidor() {
        iniciarServidor(System.out::println);
    }

    static void iniciarServidor(Consumer<String> logConsumer) {
        logger = logConsumer == null ? System.out::println : logConsumer;
        try (ServerSocket serverSocket = new ServerSocket(Utilidades.PUERTO)) {
            logServidor("Servidor iniciado en el puerto " + Utilidades.PUERTO + ".");
            logServidor("Esperando clientes...");

            while (true) {
                Socket socketCliente = serverSocket.accept();
                logServidor("[CONEXION] Nueva conexión desde " + socketCliente.getInetAddress());
                new ClientHandler(socketCliente).start();
            }
        } catch (IOException e) {
            logServidor("Error en el servidor: " + e.getMessage());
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

                String errorValidacion = Utilidades.validarNombreUsuario(nombreSolicitado);
                if (errorValidacion != null) {
                    salida.println("[SERVIDOR] Nombre de usuario inválido: " + errorValidacion);
                    cerrarConexion();
                    return;
                }

                nombreUsuario = registrarNombre(nombreSolicitado);
                if (nombreUsuario == null) {
                    salida.println("[SERVIDOR] El nombre de usuario ya está en uso.");
                    cerrarConexion();
                    return;
                }

                salida.println("Bienvenido/a " + nombreUsuario + ".");
                salida.println(Utilidades.menuAyuda());

                logServidor(nombreUsuario + " quedó conectado.");
                broadcastSistema(nombreUsuario + " se unió al chat.", nombreUsuario);

                String mensaje;
                while ((mensaje = entrada.readLine()) != null) {
                    mensaje = mensaje.trim();
                    if (mensaje.isEmpty()) {
                        salida.println("[SERVIDOR] El mensaje está vacío.");
                        continue;
                    }

                    logServidor(nombreUsuario + " -> " + mensaje);

                    if ("SALIR".equalsIgnoreCase(mensaje)) {
                        salida.println("[SERVIDOR] Desconectado. Nos vemos!");
                        break;
                    }

                    procesarComando(mensaje);
                }
            } catch (IOException e) {
                logServidor("Conexión cerrada con " + nombreUsuario + ": " + e.getMessage());
            } finally {
                desconectarCliente();
            }
        }

        private void procesarComando(String mensaje) {
            String mensajeMayus = mensaje.toUpperCase(Locale.ROOT);

            if ("/HELP".equals(mensajeMayus)) {
                salida.println(Utilidades.menuAyuda());
                return;
            }

            if ("/TIME".equals(mensajeMayus) || "/DATE".equals(mensajeMayus)) {
                salida.println("[SERVIDOR] Fecha y hora: " + Utilidades.ahora());
                return;
            }

            if ("/LIST".equals(mensajeMayus)) {
                salida.println("[SERVIDOR] Conectados: " + listarClientes());
                return;
            }

            if ("/HISTORY".equals(mensajeMayus) || "/HISTORIAL".equals(mensajeMayus)) {
                salida.println(obtenerHistorialPublico());
                return;
            }

            if (mensajeMayus.startsWith("/RESOLVE ")) {
                String expresion = mensaje.substring(9).replace("\"", "").trim();
                try {
                    double resultado = Utilidades.evaluarMatematica(expresion);
                    salida.println("[SERVIDOR] Resultado: " + resultado);
                } catch (RuntimeException e) {
                    salida.println("[SERVIDOR] Error al resolver la expresión: " + e.getMessage());
                }
                return;
            }

            if (mensajeMayus.startsWith("/ALL ")) {
                String contenido = Utilidades.limpiarTextoMensaje(mensaje.substring(5));
                if (contenido.isEmpty()) {
                    salida.println("[SERVIDOR] Debés escribir un mensaje para enviar a todos.");
                    return;
                }

                broadcastUsuario(nombreUsuario, contenido);
                salida.println("[SERVIDOR] Mensaje enviado a todos los clientes.");
                return;
            }

            if (mensaje.startsWith("/")) {
                enviarPrivado(mensaje);
                return;
            }

            salida.println("[SERVIDOR] Comando no reconocido. Usá /HELP para ver las opciones.");
        }

        private void enviarPrivado(String mensaje) {
            int primerEspacio = mensaje.indexOf(' ');
            if (primerEspacio <= 1) {
                salida.println("[SERVIDOR] Formato inválido. Usá /usuario mensaje");
                return;
            }

            String destinatario = mensaje.substring(1, primerEspacio).trim();
            String contenido = Utilidades.limpiarTextoMensaje(mensaje.substring(primerEspacio + 1));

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
                logServidor(nombreUsuario + " se desconectó.");
                broadcastSistema(nombreUsuario + " salió del chat.", nombreUsuario);
            }
            cerrarConexion();
        }

        private String registrarNombre(String nombreSolicitado) {
            String normalizado = Utilidades.normalizarNombreUsuario(nombreSolicitado);
            if (normalizado.isEmpty()) {
                return null;
            }
            ClientHandler previo = CLIENTES.putIfAbsent(normalizado.toLowerCase(Locale.ROOT), this);
            return previo == null ? normalizado : null;
        }

        private void cerrarConexion() {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void broadcastUsuario(String remitente, String mensaje) {
        registrarEnHistorial("[" + remitente + "] " + mensaje);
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

    private static void registrarEnHistorial(String entrada) {
        if (entrada == null || entrada.isBlank()) {
            return;
        }
        synchronized (HISTORIAL_PUBLICO) {
            if (HISTORIAL_PUBLICO.size() >= MAX_HISTORIAL) {
                HISTORIAL_PUBLICO.remove(0);
            }
            HISTORIAL_PUBLICO.add(Utilidades.ahora() + " " + entrada);
        }
    }

    private static String obtenerHistorialPublico() {
        synchronized (HISTORIAL_PUBLICO) {
            if (HISTORIAL_PUBLICO.isEmpty()) {
                return "[SERVIDOR] Todavía no hay mensajes públicos en el historial.";
            }
            StringBuilder sb = new StringBuilder("[SERVIDOR] Historial público (")
                    .append(HISTORIAL_PUBLICO.size())
                    .append(" mensajes):\n");
            for (String linea : HISTORIAL_PUBLICO) {
                sb.append(linea).append('\n');
            }
            return sb.toString().trim();
        }
    }

    private static void logServidor(String mensaje) {
        String linea = "[LOG " + Utilidades.ahora() + "] " + mensaje;
        logger.accept(linea);
    }
}
