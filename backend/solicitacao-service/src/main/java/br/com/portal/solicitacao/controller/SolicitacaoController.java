package br.com.portal.solicitacao.controller;

import br.com.portal.solicitacao.dto.MetricasDTO;
import br.com.portal.solicitacao.dto.SolicitacaoRequestDTO;
import br.com.portal.solicitacao.dto.SolicitacaoResponseDTO;
import br.com.portal.solicitacao.model.Categoria;
import br.com.portal.solicitacao.model.StatusSolicitacao;
import br.com.portal.solicitacao.service.SolicitacaoService;
import br.com.portal.solicitacao.service.NotificacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/solicitacoes")
@RequiredArgsConstructor
public class SolicitacaoController {

    private final SolicitacaoService service;
    private final NotificacaoService notificacoes;

    @PostMapping
    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMIN')")
    public ResponseEntity<SolicitacaoResponseDTO> criar(
            @RequestBody @Valid SolicitacaoRequestDTO dto,
            Authentication authentication) {

        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto, authentication));
    }

    @GetMapping
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarTodas(Authentication authentication) {
        return ResponseEntity.ok(service.listarTodas(authentication));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SolicitacaoResponseDTO> buscarPorId(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(service.buscarPorId(id, authentication));
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<SolicitacaoResponseDTO>> listarMinhas(Authentication authentication) {
        return ResponseEntity.ok(service.listarMinhas(authentication));
    }

    @GetMapping("/operador/buscar")
    @PreAuthorize("hasAnyRole('OPERADOR', 'ADMIN')")
    public ResponseEntity<List<SolicitacaoResponseDTO>> buscar(
            @RequestParam(required = false) String q,
            Authentication authentication) {
        return ResponseEntity.ok(service.buscarGenerica(q, authentication));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMIN')")
    public ResponseEntity<SolicitacaoResponseDTO> editar(
            @PathVariable Long id,
            @Valid @RequestBody SolicitacaoRequestDTO dto,
            Authentication authentication) {
        return ResponseEntity.ok(service.editar(id, dto, authentication));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SOLICITANTE', 'ADMIN')")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id,
            Authentication authentication) {
        service.excluir(id, authentication);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('OPERADOR')")
    public ResponseEntity<SolicitacaoResponseDTO> alterarStatus(
            @PathVariable Long id,
            @RequestParam StatusSolicitacao novoStatus,
            @RequestParam(required = false) String resposta) {
        var atualizacao = service.alterarStatus(id, novoStatus, resposta);
        var resultado = ResponseEntity.ok();
        if (atualizacao.novaResposta()) {
            resultado.header("X-Email-Status", notificacoes.notificar(atualizacao.usuarioId(), id));
        }
        return resultado.body(atualizacao.pedido());
    }

    @GetMapping("/metricas")
    public ResponseEntity<MetricasDTO> obterMetricas(Authentication authentication) {
        return ResponseEntity.ok(service.obterMetricas(authentication));
    }
}