import java.util.Locale;

public class App {

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Uso: java App [servidor|cliente]");
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "servidor" -> Servidor.iniciarServidor();
            case "cliente" -> Cliente.iniciarCliente();
            default -> System.out.println("Argumento inválido. Usá 'servidor' o 'cliente'.");
        }
    }
}
