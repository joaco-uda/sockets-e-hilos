import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

public class ClienteSwing extends JFrame {

    private final JTextField usuarioField = new JTextField();
    private final JTextField mensajeField = new JTextField();
    private final JTextArea chatArea = new JTextArea();
    private final JLabel estadoLabel = new JLabel("Desconectado");
    private final JLabel supabaseLabel = new JLabel(Utilidades.descripcionSupabase());
    private final JButton conectarButton = new JButton("Conectar");
    private final JButton desconectarButton = new JButton("Desconectar");
    private final JButton enviarTodosButton = new JButton("Enviar a todos");
    private final JButton enviarPrivadoButton = new JButton("Enviar privado");
    private final JButton agregarContactoButton = new JButton("Agregar contacto");
    private final JButton eliminarContactoButton = new JButton("Eliminar contacto");
    private final JButton recargarContactosButton = new JButton("Recargar contactos");
    private final DefaultListModel<String> contactosModel = new DefaultListModel<>();
    private final JList<String> contactosList = new JList<>(contactosModel);
    private final SupabaseContactosRepository contactosRepository = new SupabaseContactosRepository();

    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter salida;
    private Thread receptorThread;
    private String usuarioActual;

    private ClienteSwing() {
        super(Utilidades.APP_TITULO + " - Cliente");
        configurarVentana();
        configurarEventos();
        actualizarEstadoControles(false);
    }

    static void mostrar() {
        ClienteSwing ventana = new ClienteSwing();
        ventana.setVisible(true);
    }

    private void configurarVentana() {
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(980, 580);
        setMinimumSize(new Dimension(900, 520));
        setLocationRelativeTo(null);

        JPanel conexionPanel = new JPanel(new GridLayout(2, 1, 6, 6));
        JPanel filaSuperior = new JPanel(new BorderLayout(6, 6));
        filaSuperior.add(new JLabel("Usuario:"), BorderLayout.WEST);
        filaSuperior.add(usuarioField, BorderLayout.CENTER);

        JPanel botonesConexion = new JPanel(new GridLayout(1, 2, 6, 6));
        botonesConexion.add(conectarButton);
        botonesConexion.add(desconectarButton);
        filaSuperior.add(botonesConexion, BorderLayout.EAST);

        conexionPanel.add(filaSuperior);
        conexionPanel.add(estadoLabel);

        JPanel chatPanel = new JPanel(new BorderLayout(8, 8));
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatPanel.add(new JScrollPane(chatArea), BorderLayout.CENTER);

        JPanel envioPanel = new JPanel(new BorderLayout(6, 6));
        envioPanel.add(mensajeField, BorderLayout.CENTER);

        JPanel botonesEnvio = new JPanel(new GridLayout(1, 2, 6, 6));
        botonesEnvio.add(enviarTodosButton);
        botonesEnvio.add(enviarPrivadoButton);
        envioPanel.add(botonesEnvio, BorderLayout.EAST);
        chatPanel.add(envioPanel, BorderLayout.SOUTH);

        JPanel contactosPanel = new JPanel(new BorderLayout(6, 6));
        contactosPanel.setBorder(BorderFactory.createTitledBorder("Contactos guardados"));
        contactosList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactosPanel.add(new JScrollPane(contactosList), BorderLayout.CENTER);

        JPanel accionesContactos = new JPanel(new GridLayout(4, 1, 6, 6));
        accionesContactos.add(agregarContactoButton);
        accionesContactos.add(eliminarContactoButton);
        accionesContactos.add(recargarContactosButton);
        accionesContactos.add(supabaseLabel);
        contactosPanel.add(accionesContactos, BorderLayout.SOUTH);

        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.add(chatPanel, BorderLayout.CENTER);
        centro.add(contactosPanel, BorderLayout.EAST);

        add(conexionPanel, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                desconectar(false);
            }
        });
    }

    private void configurarEventos() {
        conectarButton.addActionListener(e -> conectar());
        desconectarButton.addActionListener(e -> desconectar(true));
        enviarTodosButton.addActionListener(e -> enviarATodos());
        enviarPrivadoButton.addActionListener(e -> enviarPrivado());
        agregarContactoButton.addActionListener(e -> agregarContacto());
        eliminarContactoButton.addActionListener(e -> eliminarContacto());
        recargarContactosButton.addActionListener(e -> recargarContactos());
        mensajeField.addActionListener(e -> enviarATodos());
    }

    private void conectar() {
        String usuario = usuarioField.getText().trim();
        String error = Utilidades.validarNombreUsuario(usuario);
        if (error != null) {
            mostrarError("Usuario inválido: " + error);
            return;
        }

        try {
            socket = new Socket(Utilidades.HOST, Utilidades.PUERTO);
            entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            salida = new PrintWriter(socket.getOutputStream(), true);
            usuarioActual = usuario;
            salida.println(usuarioActual);

            receptorThread = new Thread(this::leerMensajesServidor, "cliente-swing-receptor");
            receptorThread.setDaemon(true);
            receptorThread.start();

            appendChat("[CLIENTE] Conectado al servidor " + Utilidades.HOST + ":" + Utilidades.PUERTO);
            estadoLabel.setText("Conectado como " + usuarioActual);
            actualizarEstadoControles(true);
            recargarContactos();
        } catch (IOException e) {
            limpiarConexion();
            mostrarError("No se pudo conectar al servidor: " + e.getMessage());
        }
    }

    private void leerMensajesServidor() {
        try {
            String linea;
            while ((linea = entrada.readLine()) != null) {
                appendChat(linea);
            }
        } catch (IOException e) {
            appendChat("[CLIENTE] Se cerró la conexión: " + e.getMessage());
        } finally {
            SwingUtilities.invokeLater(() -> {
                limpiarConexion();
                actualizarEstadoControles(false);
                estadoLabel.setText("Desconectado");
            });
        }
    }

    private void enviarATodos() {
        String mensaje = mensajeField.getText().trim();
        if (!asegurarConexionActiva()) {
            return;
        }
        if (mensaje.isEmpty()) {
            mostrarError("Escribí un mensaje antes de enviarlo.");
            return;
        }

        salida.println("/ALL " + mensaje);
        mensajeField.setText("");
    }

    private void enviarPrivado() {
        String mensaje = mensajeField.getText().trim();
        String contacto = contactosList.getSelectedValue();

        if (!asegurarConexionActiva()) {
            return;
        }
        if (contacto == null || contacto.isBlank()) {
            mostrarError("Seleccioná un contacto para enviarle un privado.");
            return;
        }
        if (mensaje.isEmpty()) {
            mostrarError("Escribí un mensaje antes de enviarlo.");
            return;
        }

        salida.println("/" + contacto + " " + mensaje);
        appendChat("[YO -> " + contacto + "] " + mensaje);
        mensajeField.setText("");
    }

    private void agregarContacto() {
        if (usuarioActual == null || usuarioActual.isBlank()) {
            mostrarError("Conectate primero para asociar contactos a tu usuario.");
            return;
        }
        if (!contactosRepository.estaConfigurado()) {
            mostrarError("Supabase no está configurado. " + Utilidades.descripcionSupabase());
            return;
        }

        String contacto = JOptionPane.showInputDialog(
                this,
                "Usuario del contacto a guardar:",
                "Agregar contacto",
                JOptionPane.PLAIN_MESSAGE
        );
        if (contacto == null) {
            return;
        }

        contacto = contacto.trim();
        String error = Utilidades.validarNombreUsuario(contacto);
        if (error != null) {
            mostrarError("Contacto inválido: " + error);
            return;
        }
        if (contacto.equalsIgnoreCase(usuarioActual)) {
            mostrarError("No podés agregarte a vos mismo como contacto.");
            return;
        }

        try {
            contactosRepository.guardarContacto(usuarioActual, contacto);
            recargarContactos();
            appendChat("[CONTACTOS] Se guardó el contacto " + contacto + ".");
        } catch (IOException | InterruptedException e) {
            mostrarError("No se pudo guardar el contacto: " + e.getMessage());
        }
    }

    private void eliminarContacto() {
        String contacto = contactosList.getSelectedValue();
        if (usuarioActual == null || usuarioActual.isBlank()) {
            mostrarError("Conectate primero para administrar contactos.");
            return;
        }
        if (contacto == null || contacto.isBlank()) {
            mostrarError("Seleccioná un contacto para eliminar.");
            return;
        }
        if (!contactosRepository.estaConfigurado()) {
            mostrarError("Supabase no está configurado. " + Utilidades.descripcionSupabase());
            return;
        }

        try {
            contactosRepository.eliminarContacto(usuarioActual, contacto);
            recargarContactos();
            appendChat("[CONTACTOS] Se eliminó el contacto " + contacto + ".");
        } catch (IOException | InterruptedException e) {
            mostrarError("No se pudo eliminar el contacto: " + e.getMessage());
        }
    }

    private void recargarContactos() {
        contactosModel.clear();
        supabaseLabel.setText(Utilidades.descripcionSupabase());

        if (usuarioActual == null || usuarioActual.isBlank() || !contactosRepository.estaConfigurado()) {
            return;
        }

        try {
            List<String> contactos = contactosRepository.listarContactos(usuarioActual);
            for (String contacto : contactos) {
                contactosModel.addElement(contacto);
            }
        } catch (IOException | InterruptedException e) {
            appendChat("[CONTACTOS] No se pudieron cargar los contactos: " + e.getMessage());
        }
    }

    private void desconectar(boolean avisarServidor) {
        try {
            if (avisarServidor && salida != null) {
                salida.println("SALIR");
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            appendChat("[CLIENTE] Error al cerrar conexión: " + e.getMessage());
        } finally {
            limpiarConexion();
            actualizarEstadoControles(false);
            estadoLabel.setText("Desconectado");
        }
    }

    private boolean asegurarConexionActiva() {
        if (salida == null || socket == null || socket.isClosed()) {
            mostrarError("Primero tenés que conectarte al servidor.");
            return false;
        }
        return true;
    }

    private void limpiarConexion() {
        usuarioActual = null;
        socket = null;
        entrada = null;
        salida = null;
        receptorThread = null;
    }

    private void actualizarEstadoControles(boolean conectado) {
        conectarButton.setEnabled(!conectado);
        desconectarButton.setEnabled(conectado);
        usuarioField.setEditable(!conectado);
        mensajeField.setEnabled(conectado);
        enviarTodosButton.setEnabled(conectado);
        enviarPrivadoButton.setEnabled(conectado);
        agregarContactoButton.setEnabled(true);
        eliminarContactoButton.setEnabled(true);
        recargarContactosButton.setEnabled(true);
    }

    private void appendChat(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(mensaje + System.lineSeparator());
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Atención", JOptionPane.WARNING_MESSAGE);
    }
}
