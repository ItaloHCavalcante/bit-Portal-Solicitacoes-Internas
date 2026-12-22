package br.com.portal.solicitacao.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
@Slf4j
public class NotificacaoService {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${AUTH_URL:http://auth-service:8085}/interno/resposta")
    private URI destino;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    public String notificar(Long usuario, Long pedido) {
        if (usuario == null) return "SEM_DESTINATARIO";
        try {
            String token = Jwts.builder().issuer("solicitacao-service").subject("notificar-resposta")
                    .claim("usuario", usuario).claim("pedido", pedido)
                    .expiration(Date.from(Instant.now().plusSeconds(30)))
                    .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
            var request = HttpRequest.newBuilder(destino).timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.noBody()).build();
            var response = http.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() == 204) {
                return response.headers().firstValue("X-Email-Status").orElse("FALHA");
            }
            log.warn("Serviço de notificações retornou HTTP {}", response.statusCode());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException ex) {
            log.warn("Falha ao solicitar notificação ({})", ex.getClass().getSimpleName());
        }
        return "FALHA";
    }
}
