package com.portal.solicitacoes.auth_service.dto;

import com.portal.solicitacoes.auth_service.model.Role;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;

public record RegisterRequestDTO(
        @NotBlank @Size(max = 255) String nome,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @CPF @Pattern(regexp = "[0-9]{11}") String cpf,
        @NotBlank @Pattern(regexp = "[!-~]{16,64}") String senha,
        @NotNull Role role
) {}
