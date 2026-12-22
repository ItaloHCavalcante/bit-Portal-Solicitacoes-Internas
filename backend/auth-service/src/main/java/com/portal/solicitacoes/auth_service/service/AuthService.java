package com.portal.solicitacoes.auth_service.service;

import com.portal.solicitacoes.auth_service.dto.AuthResponseDTO;
import com.portal.solicitacoes.auth_service.dto.LoginRequestDTO;
import com.portal.solicitacoes.auth_service.dto.RegisterRequestDTO;
import com.portal.solicitacoes.auth_service.exception.EmailAlreadyExistsException;
import com.portal.solicitacoes.auth_service.exception.InvalidCredentialsException;
import com.portal.solicitacoes.auth_service.model.Usuario;
import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import com.portal.solicitacoes.auth_service.model.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public void registrar(RegisterRequestDTO dto) {
        if (dto.role() != Role.ROLE_SOLICITANTE && dto.role() != Role.ROLE_OPERADOR) {
            throw new IllegalArgumentException("Perfil inválido.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(dto.email()) || usuarioRepository.existsByCpf(dto.cpf())) {
            throw new EmailAlreadyExistsException("E-mail ou CPF já cadastrado.");
        }
        usuarioRepository.save(Usuario.builder()
                .nome(dto.nome().strip())
                .email(dto.email())
                .cpf(dto.cpf())
                .senha(passwordEncoder.encode(dto.senha()))
                .role(dto.role())
                .build());
    }

    public Usuario validarSenha(LoginRequestDTO dto) {
        Usuario usuario = usuarioRepository.findByEmail(dto.email())
                .orElseThrow(() -> new InvalidCredentialsException("E-mail ou senha incorretos."));

        if (!passwordEncoder.matches(dto.senha(), usuario.getSenha())) {
            throw new InvalidCredentialsException("E-mail ou senha incorretos.");
        }

        return usuario;
    }

    public AuthResponseDTO sessao(Usuario usuario) {
        String token = jwtService.gerarToken(usuario);

        return new AuthResponseDTO(
                token,
                usuario.getNome(),
                usuario.getEmail(),
                usuario.getRole().name()
        );
    }
}