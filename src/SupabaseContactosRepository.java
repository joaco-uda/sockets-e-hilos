import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SupabaseContactosRepository {

    private static final Pattern CONTACTO_PATTERN =
            Pattern.compile("\"contact_username\"\\s*:\\s*\"([A-Za-z0-9_]+)\"");

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    boolean estaConfigurado() {
        return Utilidades.supabaseConfigurado();
    }

    List<String> listarContactos(String ownerUsername) throws IOException, InterruptedException {
        validarOwner(ownerUsername);

        HttpRequest request = requestBuilder(
                "/rest/v1/contactos?owner_username=eq." + encode(ownerUsername)
                        + "&select=contact_username&order=contact_username.asc"
        ).GET().build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        validarRespuesta(response, "No se pudieron listar los contactos");

        List<String> contactos = new ArrayList<>();
        Matcher matcher = CONTACTO_PATTERN.matcher(response.body());
        while (matcher.find()) {
            contactos.add(matcher.group(1));
        }
        return contactos;
    }

    void guardarContacto(String ownerUsername, String contactUsername) throws IOException, InterruptedException {
        validarOwner(ownerUsername);
        validarContacto(contactUsername);

        String payload = "[{\"owner_username\":\"" + ownerUsername + "\",\"contact_username\":\"" + contactUsername + "\"}]";
        HttpRequest request = requestBuilder("/rest/v1/contactos")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        validarRespuesta(response, "No se pudo guardar el contacto");
    }

    void eliminarContacto(String ownerUsername, String contactUsername) throws IOException, InterruptedException {
        validarOwner(ownerUsername);
        validarContacto(contactUsername);

        HttpRequest request = requestBuilder(
                "/rest/v1/contactos?owner_username=eq." + encode(ownerUsername)
                        + "&contact_username=eq." + encode(contactUsername)
        ).DELETE().build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        validarRespuesta(response, "No se pudo eliminar el contacto");
    }

    private HttpRequest.Builder requestBuilder(String path) {
        String baseUrl = Utilidades.obtenerSupabaseUrl();
        String anonKey = Utilidades.obtenerSupabaseAnonKey();

        return HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(15))
                .header("apikey", anonKey)
                .header("Authorization", "Bearer " + anonKey);
    }

    private void validarRespuesta(HttpResponse<String> response, String mensajeBase) throws IOException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return;
        }
        throw new IOException(mensajeBase + ". HTTP " + status + ": " + response.body());
    }

    private void validarOwner(String ownerUsername) {
        String error = Utilidades.validarNombreUsuario(ownerUsername);
        if (error != null) {
            throw new IllegalArgumentException("Owner inválido: " + error);
        }
    }

    private void validarContacto(String contactUsername) {
        String error = Utilidades.validarNombreUsuario(contactUsername);
        if (error != null) {
            throw new IllegalArgumentException("Contacto inválido: " + error);
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
