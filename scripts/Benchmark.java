import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Arrays;
import java.util.Locale;

/**
 * Latencia de GET /api/tasks/{id}: conexión HTTP reutilizada frente a una conexión nueva por petición.
 *
 * <p>Uso, con la API en marcha: java scripts/Benchmark.java [url]
 *
 * <p>Los dos modos usan el mismo cliente; solo cambia la cabecera Connection. Se alternan por bloques para que
 * el calentamiento de la JVM no favorezca a ninguno. Crea una tarea y la borra al terminar.
 */
public class Benchmark {

    private static final int WARM_UP = 1_000;
    private static final int BLOCKS = 10;
    private static final int REQUESTS_PER_BLOCK = 200;

    public static void main(String[] args) throws Exception {
        // HttpClient reserva la cabecera Connection; hay que permitirla antes de crearlo.
        System.setProperty("jdk.httpclient.allowRestrictedHeaders", "connection");
        String base = args.length > 0 ? args[0] : "http://127.0.0.1:8080";
        HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

        HttpResponse<String> created = client.send(HttpRequest.newBuilder(URI.create(base + "/api/tasks"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"title\": \"Tarea del benchmark\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        if (created.statusCode() != 201) {
            throw new IllegalStateException("No se pudo crear la tarea: " + created.statusCode());
        }
        URI task = URI.create(created.headers().firstValue("Location").orElseThrow());

        try {
            HttpRequest reused = HttpRequest.newBuilder(task).build();
            HttpRequest fresh = HttpRequest.newBuilder(task).header("Connection", "close").build();
            measure(client, reused, WARM_UP);
            measure(client, fresh, WARM_UP);

            long[] reusedTimes = new long[0];
            long[] freshTimes = new long[0];
            for (int block = 0; block < BLOCKS; block++) {
                reusedTimes = concat(reusedTimes, measure(client, reused, REQUESTS_PER_BLOCK));
                freshTimes = concat(freshTimes, measure(client, fresh, REQUESTS_PER_BLOCK));
            }

            System.out.printf("GET %s, %d peticiones por modo, en serie%n%n", task.getPath(), reusedTimes.length);
            System.out.println("| Modo HTTP | p50 (ms) | p95 (ms) |");
            System.out.println("|---|---|---|");
            print("Reutilizada (keep-alive)", reusedTimes);
            print("Nueva (close)", freshTimes);
        } finally {
            client.send(HttpRequest.newBuilder(task).DELETE().build(), HttpResponse.BodyHandlers.discarding());
        }
    }

    private static long[] measure(HttpClient client, HttpRequest request, int count) throws Exception {
        long[] times = new long[count];
        for (int i = 0; i < count; i++) {
            long start = System.nanoTime();
            int status = client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
            times[i] = System.nanoTime() - start;
            if (status != 200) {
                throw new IllegalStateException("Respuesta inesperada: " + status);
            }
        }
        return times;
    }

    private static long[] concat(long[] first, long[] second) {
        long[] all = Arrays.copyOf(first, first.length + second.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }

    private static void print(String mode, long[] times) {
        long[] sorted = times.clone();
        Arrays.sort(sorted);
        System.out.printf(Locale.ROOT, "| %s | %.2f | %.2f |%n", mode, percentile(sorted, 50), percentile(sorted, 95));
    }

    private static double percentile(long[] sorted, int percent) {
        return sorted[(int) Math.ceil(sorted.length * percent / 100.0) - 1] / 1_000_000.0;
    }
}
