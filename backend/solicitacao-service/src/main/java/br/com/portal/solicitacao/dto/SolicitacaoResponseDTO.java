package br.com.portal.solicitacao.dto;

import br.com.portal.solicitacao.model.Categoria;
import br.com.portal.solicitacao.model.StatusSolicitacao;

import java.time.LocalDateTime;

public record SolicitacaoResponseDTO(
        Long id,
        String titulo,
        String descricao,
        Categoria categoria,
        StatusSolicitacao status,
        String solicitanteNome,
        LocalDateTime dataCriacao,
        LocalDateTime dataConclusao,
        String respostaOperador
) {}