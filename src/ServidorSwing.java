import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public class ServidorSwing extends JFrame {

    private final JTextArea areaLog = new JTextArea();
    private final JLabel estadoLabel = new JLabel("Servidor detenido");
    private final JButton iniciarButton = new JButton("Iniciar servidor");

    private ServidorSwing() {
        super(Utilidades.APP_TITULO + " - Servidor");
        configurarVentana();
        configurarEventos();
    }

    static void mostrar() {
        ServidorSwing ventana = new ServidorSwing();
        ventana.setVisible(true);
    }

    private void configurarVentana() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(760, 460);
        setLocationRelativeTo(null);

        areaLog.setEditable(false);
        areaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(estadoLabel, BorderLayout.CENTER);
        top.add(iniciarButton, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(areaLog), BorderLayout.CENTER);
    }

    private void configurarEventos() {
        iniciarButton.addActionListener(e -> iniciarServidor());
    }

    private void iniciarServidor() {
        iniciarButton.setEnabled(false);
        estadoLabel.setText("Servidor corriendo en puerto " + Utilidades.PUERTO);

        Thread hiloServidor = new Thread(() -> Servidor.iniciarServidor(this::appendLog), "servidor-swing");
        hiloServidor.setDaemon(true);
        hiloServidor.start();
    }

    private void appendLog(String linea) {
        SwingUtilities.invokeLater(() -> {
            areaLog.append(linea + System.lineSeparator());
            areaLog.setCaretPosition(areaLog.getDocument().getLength());
        });
    }
}
