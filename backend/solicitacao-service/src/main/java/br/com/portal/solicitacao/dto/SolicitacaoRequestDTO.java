package br.com.portal.solicitacao.dto;

import br.com.portal.solicitacao.model.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SolicitacaoRequestDTO(
        @NotBlank(message = "O título é obrigatório")
        @jakarta.validation.constraints.Size(max = 255) String titulo,

        @NotBlank(message = "A descrição é obrigatória")
        String descricao,

        @NotNull(message = "A categoria é obrigatória")
        Categoria categoria
) {}