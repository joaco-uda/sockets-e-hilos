import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Utilidades {

    static final int PUERTO = 5001;
    static final String HOST = "localhost";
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

    static String ahora() {
        return LocalDateTime.now().format(FORMATO_FECHA);
    }

    static void log(String mensaje) {
        System.out.println("[LOG " + ahora() + "] " + mensaje);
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
