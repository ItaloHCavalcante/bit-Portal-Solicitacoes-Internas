package com.portal.solicitacoes.auth_service.service;

import com.portal.solicitacoes.auth_service.exception.InvalidCredentialsException;
import com.portal.solicitacoes.auth_service.model.Role;
import com.portal.solicitacoes.auth_service.model.Usuario;
import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;

@Service
@RequiredArgsConstructor
public class VerificacaoService {
    public static final Duration VALIDADE = Duration.ofDays(15);
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final EmailService emails;
    private final PasswordEncoder encoder;

    @Value("${ADMIN_OTP_EMAIL:}")
    private String emailAdmin;

    public record Desafio(UUID desafio, String destino, int aguardar) {}
    public record Confirmacao(Usuario usuario, String dispositivo) {}
    private record Pendente(Long id, UUID desafio, String destino, String hash, int erros, int espera) {}

    public static class Limite extends RuntimeException {
        public Limite(String mensagem) { super(mensagem); }
    }
    public static class FalhaEnvio extends RuntimeException {}

    private String destino(Usuario u) {
        if (u.getRole() == Role.ROLE_ADMIN && "admin@psi.local".equalsIgnoreCase(u.getEmail())) {
            if (emailAdmin.isBlank()) throw new FalhaEnvio();
            return emailAdmin.strip();
        }
        return u.getEmail();
    }

    private String hash(String token) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(token.getBytes(UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean confiavel(Usuario u, String dispositivo) {
        return dispositivo != null && Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM login_dispositivos
                WHERE usuario_id=? AND destino=? AND token_hash=? AND expira>now())
                """, Boolean.class, u.getId(), destino(u), hash(dispositivo)));
    }

    private Pendente pendente(UUID id) {
        return jdbc.query("""
                SELECT *, ceil(extract(epoch FROM enviado + interval '60 seconds' - now())) AS espera
                FROM login_desafios WHERE desafio=? AND expira>now() FOR UPDATE
                """, (rs, i) -> new Pendente(rs.getLong("usuario_id"), id, rs.getString("destino"),
                rs.getString("codigo_hash"), rs.getInt("erros"), rs.getInt("espera")), id)
                .stream().findFirst().orElseThrow(() -> new InvalidCredentialsException(
                        "Código expirado ou já utilizado. Volte e entre novamente."));
    }

    private void verificarLimite(Pendente p) {
        if (p.erros() >= 5) throw new Limite("Limite de tentativas atingido. Aguarde 10 minutos e entre novamente.");
    }

    @Transactional
    public Desafio iniciar(Usuario u) {
        jdbc.queryForObject("SELECT id FROM tb_usuarios WHERE id=? FOR UPDATE", Long.class, u.getId());
        jdbc.update("DELETE FROM login_dispositivos WHERE expira<=now()");
        jdbc.update("DELETE FROM login_desafios WHERE expira<=now()");
        var existente = jdbc.query("SELECT desafio FROM login_desafios WHERE usuario_id=?",
                (rs, i) -> rs.getObject(1, UUID.class), u.getId());
        return enviar(u, existente.isEmpty() ? null : pendente(existente.get(0)));
    }

    @Transactional
    public Desafio reenviar(UUID id) {
        Pendente p = pendente(id);
        return enviar(consultar(p), p);
    }

    private Desafio enviar(Usuario usuario, Pendente anterior) {
        if (anterior != null) {
            verificarLimite(anterior);
            if (anterior.espera() > 0) throw new Limite("Aguarde " + anterior.espera() + " s para pedir outro código.");
        }
        String email = destino(usuario);
        String codigo = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO login_desafios(usuario_id, desafio, destino, codigo_hash, expira)
                VALUES (?, ?, ?, ?, now()+interval '10 minutes')
                ON CONFLICT (usuario_id) DO UPDATE SET desafio=excluded.desafio, destino=excluded.destino,
                    codigo_hash=excluded.codigo_hash, enviado=now(), expira=excluded.expira
                """, usuario.getId(), id, email, encoder.encode(codigo));
        if (emails.codigo(email, codigo) != EmailService.Resultado.ENVIADO) throw new FalhaEnvio();
        return new Desafio(id, email.charAt(0) + "***" + email.substring(email.lastIndexOf('@')), 60);
    }

    private Usuario consultar(Pendente p) {
        return usuarios.findById(p.id()).filter(u -> destino(u).equals(p.destino()))
                .orElseThrow(() -> new InvalidCredentialsException("Conta alterada. Entre novamente."));
    }

    // A contagem de erros precisa sobreviver à rejeição do código.
    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public Confirmacao confirmar(UUID id, String codigo, boolean lembrar) {
        Pendente p = pendente(id);
        verificarLimite(p);
        if (!encoder.matches(codigo, p.hash())) {
            jdbc.update("UPDATE login_desafios SET erros=erros+1 WHERE desafio=?", id);
            throw new InvalidCredentialsException(p.erros() == 4
                    ? "Limite de tentativas atingido. Aguarde 10 minutos e entre novamente."
                    : "Código incorreto. Tentativas restantes: " + (4 - p.erros()));
        }
        Usuario usuario = consultar(p);
        jdbc.update("DELETE FROM login_desafios WHERE desafio=?", id);
        String dispositivo = null;
        if (lembrar) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            dispositivo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            jdbc.update("""
                    INSERT INTO login_dispositivos(token_hash, usuario_id, destino, expira)
                    VALUES (?, ?, ?, now() + ? * interval '1 second')
                    """, hash(dispositivo), usuario.getId(), p.destino(), VALIDADE.toSeconds());
        }
        return new Confirmacao(usuario, dispositivo);
    }
}
