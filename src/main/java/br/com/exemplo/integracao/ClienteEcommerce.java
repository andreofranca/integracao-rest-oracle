package br.com.exemplo.integracao;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Cliente HTTP da integração de saída (ERP -> e-commerce).
 * Envia a chave de idempotência no header para o outro lado
 * também conseguir deduplicar, e repete só erro transitório.
 */
public class ClienteEcommerce {

    public record Resultado(int httpStatus, String corpo, int tentativas) {
        public boolean sucesso() {
            return httpStatus >= 200 && httpStatus < 300;
        }
    }

    private final HttpClient http;
    private final String baseUrl;
    private final PoliticaRetry retry;
    private final Supplier<String> token;

    public ClienteEcommerce(String baseUrl, PoliticaRetry retry,
                            Supplier<String> token) {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.baseUrl = baseUrl;
        this.retry = retry;
        this.token = token;
    }

    public Resultado enviarPedido(String chaveIdempotencia, String json)
            throws InterruptedException {
        int tentativa = 0;
        while (true) {
            tentativa++;
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/pedidos"))
                        .timeout(Duration.ofSeconds(10))
                        .header("Content-Type", "application/json")
                        .header("Idempotency-Key", chaveIdempotencia)
                        .header("Authorization", "Bearer " + token.get())
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();
                HttpResponse<String> resp =
                        http.send(req, HttpResponse.BodyHandlers.ofString());
                if (!retry.deveRepetir(tentativa, resp.statusCode(), false)) {
                    return new Resultado(resp.statusCode(), resp.body(), tentativa);
                }
            } catch (java.io.IOException e) {
                if (!retry.deveRepetir(tentativa, null, true)) {
                    return new Resultado(0, e.getMessage(), tentativa);
                }
            }
            Thread.sleep(retry.espera(tentativa).toMillis());
        }
    }
}
