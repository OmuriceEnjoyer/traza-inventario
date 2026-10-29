package com.traza.backend.repository;

import com.traza.backend.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsername(String username);

    Optional<Usuario> findByEmail(String email);
    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Usuario> findByEmpresaIdOrderByUsernameAsc(Long empresaId);

    long countByEmpresaIdAndRoleAndEnabledTrue(Long empresaId, com.traza.backend.entity.Role role);

    /** Solo para reiniciar la demo: borra lo que cuelga de una empresa. */
    void deleteByEmpresaId(Long empresaId);
}