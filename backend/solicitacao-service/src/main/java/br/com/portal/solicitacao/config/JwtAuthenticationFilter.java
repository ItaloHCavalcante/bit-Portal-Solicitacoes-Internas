package br.com.portal.solicitacao.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${AUTH_URL:http://auth-service:8085}/api/auth/sessao")
    private URI sessionUri;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();

    // A conta pode ter sido excluída ou alterada desde a emissão do token.
    private int verificarSessao(String header) {
        var request = HttpRequest.newBuilder(sessionUri).timeout(Duration.ofSeconds(5))
                .header("Authorization", header).GET().build();
        try {
            return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return 503;
        } catch (IOException ex) {
            return 503;
        }
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            try {
                Claims claims = Jwts.parser()
                        .verifyWith(
                                Keys.hmacShaKeyFor(
                                        secretKey.getBytes(StandardCharsets.UTF_8)
                                )
                        )
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String email = claims.getSubject();
                String nome = claims.get("nome", String.class);
                String role = claims.get("role", String.class);
                Long userId = claims.get("id", Long.class);

                if (Boolean.TRUE.equals(claims.get("mfa")) && email != null && role != null && userId != null && nome != null && claims.getExpiration() != null) {
                    if ("ROLE_SOLICITANTE".equals(role)) {
                        int status = verificarSessao(authHeader);
                        if (status != 204) {
                            response.setStatus(status == 401 || status == 403 ? 401 : 503);
                            return;
                        }
                    }
                    String formattedRole = role.startsWith("ROLE_") ? role : "ROLE_" + role;

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    nome,
                                    userId,
                                    Collections.singletonList(
                                            new SimpleGrantedAuthority(formattedRole)
                                    )
                            );

                    SecurityContextHolder
                            .getContext()
                            .setAuthentication(authentication);
                }

            } catch (Exception e) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}