package com.portal.solicitacoes.auth_service.config;

import com.portal.solicitacoes.auth_service.model.Role;
import com.portal.solicitacoes.auth_service.model.Usuario;
import com.portal.solicitacoes.auth_service.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;

    @Value("${ADMIN_EMAIL:}")
    private String email;
    @Value("${ADMIN_PASSWORD:}")
    private String senha;

    @Override
    public void run(ApplicationArguments args) {
        if (usuarios.existsByRole(Role.ROLE_ADMIN) || email.isBlank() || senha.isBlank()) return;
        if (usuarios.existsByEmailIgnoreCase(email) || !senha.matches("[!-~]{16,64}")) {
            throw new IllegalStateException("Confira o e-mail e a senha do administrador inicial.");
        }
        usuarios.save(Usuario.builder().nome("Administrador").email(email)
                .senha(encoder.encode(senha)).role(Role.ROLE_ADMIN).build());
    }
}
