package com.portal.solicitacoes.auth_service.config;

import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import com.portal.solicitacoes.auth_service.service.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@RequiredArgsConstructor
class AdminFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UsuarioRepository usuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                var claims = jwt.validar(header.substring(7));
                if (claims.getExpiration() != null && "solicitacao-service".equals(claims.getIssuer())
                        && "notificar-resposta".equals(claims.getSubject())) {
                    SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(claims, null,
                                    List.of(new SimpleGrantedAuthority("NOTIFICAR_RESPOSTA"))));
                } else if (Boolean.TRUE.equals(claims.get("mfa")) && claims.getExpiration() != null && claims.getSubject() != null) {
                    usuarios.findByEmail(claims.getSubject())
                            .filter(u -> u.getId().equals(claims.get("id", Long.class)))
                            .filter(u -> u.getNome().equals(claims.get("nome")))
                            .filter(u -> u.getRole().name().equals(claims.get("role")))
                            .ifPresent(u -> SecurityContextHolder.getContext().setAuthentication(
                                    new UsernamePasswordAuthenticationToken(u.getEmail(), null,
                                            List.of(new SimpleGrantedAuthority(u.getRole().name())))));
                }
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
