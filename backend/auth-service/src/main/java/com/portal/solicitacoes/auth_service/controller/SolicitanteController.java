package com.portal.solicitacoes.auth_service.controller;

import com.portal.solicitacoes.auth_service.model.Role;
import com.portal.solicitacoes.auth_service.model.Usuario;
import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.br.CPF;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/solicitantes")
@RequiredArgsConstructor
public class SolicitanteController {
    private final UsuarioRepository usuarios;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public record Resumo(Long id, String nome, String email, String finalCpf) {}
    public record Dados(@NotBlank @Size(max = 255) String nome,
                        @NotBlank @Email @Size(max = 255) String email,
                        @CPF @Pattern(regexp = "[0-9]{11}") String cpf) {}

    private Usuario solicitante(Long id) {
        return usuarios.findByIdAndRole(id, Role.ROLE_SOLICITANTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public List<Resumo> listar() {
        return usuarios.findByRoleOrderByNomeAsc(Role.ROLE_SOLICITANTE).stream()
                .map(u -> new Resumo(u.getId(), u.getNome(), u.getEmail(),
                        u.getCpf() == null ? null : u.getCpf().substring(9)))
                .toList();
    }

    @GetMapping("/{id}")
    public Dados consultar(@PathVariable Long id) {
        Usuario usuario = solicitante(id);
        return new Dados(usuario.getNome(), usuario.getEmail(), usuario.getCpf());
    }

    @PutMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void atualizar(@PathVariable Long id, @RequestBody @Valid Dados dados) {
        Usuario usuario = solicitante(id);
        if (usuario.getCpf() != null && dados.cpf() == null) {
            throw new IllegalArgumentException("CPF obrigatório.");
        }
        if (usuarios.existsByEmailIgnoreCaseAndIdNot(dados.email(), id)
                || (dados.cpf() != null && usuarios.existsByCpfAndIdNot(dados.cpf(), id))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        if (!usuario.getEmail().equals(dados.email())) {
            jdbc.update("DELETE FROM login_desafios WHERE usuario_id = ?", id);
            jdbc.update("DELETE FROM login_dispositivos WHERE usuario_id = ?", id);
        }
        usuario.setNome(dados.nome().strip());
        usuario.setEmail(dados.email());
        usuario.setCpf(dados.cpf());
    }

    @DeleteMapping("/{id}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        usuarios.delete(solicitante(id));
    }
}
