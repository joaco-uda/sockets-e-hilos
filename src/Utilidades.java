import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Utilidades {

    static final int PUERTO = 5001;
    static final String HOST = "localhost";
    static final String APP_TITULO = "Chat Socket con Swing";
    static final int USUARIO_MIN = 3;
    static final int USUARIO_MAX = 20;
    static final String USUARIO_REGEX = "^[A-Za-z0-9_]+$";
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private Utilidades() {
    }

    static String menuAyuda() {
        return """
                [SERVIDOR] Comandos disponibles:
                /HELP                 -> muestra esta ayuda
                /TIME o /DATE         -> consulta fecha y hora
                /RESOLVE "2+2*5"      -> resuelve una expresión matemática
                /LIST                 -> lista clientes conectados
                /HISTORY              -> muestra historial de mensajes públicos
                /ALL "hola a todos"   -> envía mensaje a todos
                /usuario "hola"       -> envía mensaje privado
                SALIR                 -> cierra la conexión
                """;
    }

    static String limpiarTextoMensaje(String texto) {
        return texto == null ? "" : texto.replace("\"", "").trim();
    }

    static String normalizarNombreUsuario(String nombreUsuario) {
        return nombreUsuario == null ? "" : nombreUsuario.trim();
    }

    static String validarNombreUsuario(String nombreUsuario) {
        String normalizado = normalizarNombreUsuario(nombreUsuario);
        if (normalizado.isEmpty()) {
            return "no puede estar vacío.";
        }
        if (normalizado.length() < USUARIO_MIN) {
            return "debe tener al menos " + USUARIO_MIN + " caracteres.";
        }
        if (normalizado.length() > USUARIO_MAX) {
            return "no puede superar los " + USUARIO_MAX + " caracteres.";
        }
        if (normalizado.contains(" ")) {
            return "no puede contener espacios.";
        }
        if (!normalizado.matches(USUARIO_REGEX)) {
            return "solo puede contener letras, números y guion bajo.";
        }
        return null;
    }

    static String ahora() {
        return LocalDateTime.now().format(FORMATO_FECHA);
    }

    static void log(String mensaje) {
        System.out.println("[LOG " + ahora() + "] " + mensaje);
    }

    static String obtenerSupabaseUrl() {
        String property = System.getProperty("supabase.url", "").trim();
        if (!property.isEmpty()) {
            return property;
        }
        return System.getenv().getOrDefault("SUPABASE_URL", "").trim();
    }

    static String obtenerSupabaseAnonKey() {
        String property = System.getProperty("supabase.anonKey", "").trim();
        if (!property.isEmpty()) {
            return property;
        }
        return System.getenv().getOrDefault("SUPABASE_ANON_KEY", "").trim();
    }

    static boolean supabaseConfigurado() {
        return !obtenerSupabaseUrl().isEmpty() && !obtenerSupabaseAnonKey().isEmpty();
    }

    static String descripcionSupabase() {
        if (supabaseConfigurado()) {
            return "Supabase configurado";
        }
        return "Configurá SUPABASE_URL y SUPABASE_ANON_KEY";
    }

    static double evaluarMatematica(final String str) {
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
