import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class Cliente {

    private Cliente() {
    }

    static void iniciarCliente() {
        try (Socket socket = new Socket(Utilidades.HOST, Utilidades.PUERTO);
             BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Conectado al servidor " + Utilidades.HOST + ":" + Utilidades.PUERTO);
            System.out.print("Elegí tu nombre de usuario: ");
            String nombreSolicitado = scanner.nextLine().trim();
            String errorValidacion = Utilidades.validarNombreUsuario(nombreSolicitado);
            if (errorValidacion != null) {
                System.out.println("Nombre inválido: " + errorValidacion);
                return;
            }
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
}
