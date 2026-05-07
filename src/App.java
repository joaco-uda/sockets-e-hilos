import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class App {

    public static void main(String[] args) {
        if (args.length == 0) {
            mostrarSelectorInicial();
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "servidor" -> SwingUtilities.invokeLater(ServidorSwing::mostrar);
            case "cliente" -> SwingUtilities.invokeLater(ClienteSwing::mostrar);
            case "servidor-cli" -> Servidor.iniciarServidor();
            case "cliente-cli" -> Cliente.iniciarCliente();
            default -> System.out.println("Argumento inválido. Usá 'servidor', 'cliente', 'servidor-cli' o 'cliente-cli'.");
        }
    }

    private static void mostrarSelectorInicial() {
        SwingUtilities.invokeLater(() -> {
            String[] opciones = {"Servidor", "Cliente", "Servidor CLI", "Cliente CLI"};
            int opcion = JOptionPane.showOptionDialog(
                    null,
                    "Elegí cómo querés iniciar la aplicación.",
                    "Chat Socket con Swing",
                    JOptionPane.DEFAULT_OPTION,
                    JOptionPane.QUESTION_MESSAGE,
                    null,
                    opciones,
                    opciones[0]
            );

            switch (opcion) {
                case 0 -> ServidorSwing.mostrar();
                case 1 -> ClienteSwing.mostrar();
                case 2 -> Servidor.iniciarServidor();
                case 3 -> Cliente.iniciarCliente();
                default -> {
                }
            }
        });
    }
}
