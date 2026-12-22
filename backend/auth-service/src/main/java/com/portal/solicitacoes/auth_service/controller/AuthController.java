package com.portal.solicitacoes.auth_service.controller;

import com.portal.solicitacoes.auth_service.dto.RegisterRequestDTO;
import com.portal.solicitacoes.auth_service.service.AuthService;
import com.portal.solicitacoes.auth_service.service.EmailService;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController

@RequiredArgsConstructor

public class AuthController {

    private final AuthService authService;
    private final EmailService emails;

    @PostMapping("/interno/resposta")
    public ResponseEntity<Void> notificar(@AuthenticationPrincipal Claims evento) {
        var resultado = emails.resposta(evento.get("usuario", Long.class), evento.get("pedido", Long.class));
        return ResponseEntity.noContent().header("X-Email-Status", resultado.name()).build();
    }

    @GetMapping("/api/auth/sessao")
    public ResponseEntity<Void> sessao() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/admin/usuarios")
    public ResponseEntity<Map<String, EmailService.Resultado>> registrar(@RequestBody @Valid RegisterRequestDTO dto) {
        authService.registrar(dto);
        return ResponseEntity.status(201).body(Map.of("emailStatus", emails.boasVindas(dto.email(), dto.senha())));
    }
}
