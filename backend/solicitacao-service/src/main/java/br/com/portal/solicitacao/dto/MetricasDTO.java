package br.com.portal.solicitacao.dto;

public record MetricasDTO(
        long totalSolicitacoes,
        long solicitacoesAbertas,
        long solicitacoesEmAtendimento,
        long solicitacoesConcluidas
) {}