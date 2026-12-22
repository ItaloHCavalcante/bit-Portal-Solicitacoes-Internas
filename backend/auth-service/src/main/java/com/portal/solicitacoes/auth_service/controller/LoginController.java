package com.portal.solicitacoes.auth_service.controller;

import com.portal.solicitacoes.auth_service.dto.AuthResponseDTO;
import com.portal.solicitacoes.auth_service.dto.LoginRequestDTO;
import com.portal.solicitacoes.auth_service.service.AuthService;
import com.portal.solicitacoes.auth_service.service.VerificacaoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class LoginController {
    private static final String COOKIE = "psi_dispositivo";
    private final AuthService auth;
    private final VerificacaoService verificacao;

    public record Codigo(@NotNull UUID desafio, @NotNull @Pattern(regexp = "[0-9]{6}") String codigo,
                         boolean lembrar) {}
    public record Reenvio(@NotNull UUID desafio) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequestDTO dto,
                                   @CookieValue(name = COOKIE, required = false) String dispositivo) {
        var usuario = auth.validarSenha(dto);
        if (verificacao.confiavel(usuario, dispositivo)) return ResponseEntity.ok(auth.sessao(usuario));
        return ResponseEntity.accepted().body(verificacao.iniciar(usuario));
    }

    @PostMapping("/reenviar")
    public VerificacaoService.Desafio reenviar(@Valid @RequestBody Reenvio pedido) {
        return verificacao.reenviar(pedido.desafio());
    }

    @PostMapping("/confirmar")
    public ResponseEntity<AuthResponseDTO> confirmar(@Valid @RequestBody Codigo dto, HttpServletRequest request) {
        var confirmacao = verificacao.confirmar(dto.desafio(), dto.codigo(), dto.lembrar());
        var resposta = ResponseEntity.ok();
        if (confirmacao.dispositivo() != null) {
            var cookie = ResponseCookie.from(COOKIE, confirmacao.dispositivo())
                    .httpOnly(true).secure(request.isSecure() || "https".equalsIgnoreCase(request.getScheme()))
                    .sameSite("Strict").path("/api/auth/login").maxAge(VerificacaoService.VALIDADE).build();
            resposta.header(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return resposta.body(auth.sessao(confirmacao.usuario()));
    }

    @ExceptionHandler(VerificacaoService.Limite.class)
    public ResponseEntity<?> limite(VerificacaoService.Limite erro) {
        return ResponseEntity.status(429).body(Map.of("erro", erro.getMessage()));
    }

    @ExceptionHandler(VerificacaoService.FalhaEnvio.class)
    public ResponseEntity<?> falha() {
        return ResponseEntity.status(503).body(Map.of("erro",
                "Não foi possível enviar o código. Tente novamente ou fale com o administrador."));
    }
}
