package com.portal.solicitacoes.auth_service.repository;

import com.portal.solicitacoes.auth_service.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;
import com.portal.solicitacoes.auth_service.model.Role;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByCpf(String cpf);
    boolean existsByRole(Role role);
    List<Usuario> findByRoleOrderByNomeAsc(Role role);
    Optional<Usuario> findByIdAndRole(Long id, Role role);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    boolean existsByCpfAndIdNot(String cpf, Long id);
}