package com.traza.backend.service;

import com.traza.backend.entity.Role;
import com.traza.backend.entity.Usuario;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** El dueño crea y administra a los encargados de su restaurante. */
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<Usuario> deLaEmpresa(Long empresaId) {
        return usuarioRepository.findByEmpresaIdOrderByUsernameAsc(empresaId);
    }

    @Transactional
    public Usuario crear(String username, String email, String password,
                         String firstName, String lastName, Role role, Usuario creador) {
        if (usuarioRepository.existsByUsername(username)) {
            throw new ConflictException("El usuario '" + username + "' ya está en uso");
        }
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflictException("El correo '" + email + "' ya está en uso");
        }
        return usuarioRepository.save(Usuario.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .firstName(firstName)
                .lastName(lastName)
                .role(role == null ? Role.ENCARGADO : role)
                .enabled(true)
                .empresa(creador.getEmpresa())
                .build());
    }

    /**
     * Cambia rol o habilitación. Hay dos cosas que no se pueden hacer, y las dos
     * dejarían el restaurante sin nadie que pueda administrarlo desde dentro de
     * la aplicación:
     *
     * <ul>
     *   <li>cambiarse el rol a uno mismo;</li>
     *   <li>deshabilitarse siendo el único dueño activo.</li>
     * </ul>
     */
    @Transactional
    public Usuario actualizar(Long id, Role nuevoRol, Boolean habilitado, Usuario quienEdita) {
        Usuario usuario = usuarioRepository
                .findByIdAndEmpresaId(id, quienEdita.getEmpresa().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario con id=" + id + " no encontrado en su empresa"));

        boolean esElMismo = usuario.getId().equals(quienEdita.getId());

        if (nuevoRol != null && nuevoRol != usuario.getRole()) {
            if (esElMismo) {
                throw new ConflictException(
                        "No puedes cambiarte el rol a ti mismo. Pídeselo a otro dueño.");
            }
            if (usuario.getRole() == Role.DUENO) {
                exigirQueQuedeOtroDuenio(usuario, "quitarle el rol de dueño a");
            }
            usuario.setRole(nuevoRol);
        }

        if (habilitado != null && habilitado != usuario.isEnabled()) {
            if (!habilitado && usuario.getRole() == Role.DUENO) {
                exigirQueQuedeOtroDuenio(usuario, "deshabilitar a");
            }
            usuario.setEnabled(habilitado);
        }

        return usuarioRepository.save(usuario);
    }

    private void exigirQueQuedeOtroDuenio(Usuario usuario, String accion) {
        long duenios = usuarioRepository.countByEmpresaIdAndRoleAndEnabledTrue(
                usuario.getEmpresa().getId(), Role.DUENO);
        if (duenios <= 1) {
            throw new ConflictException(
                    "No se puede %s '%s': es el único dueño activo del restaurante. Crea otro dueño primero."
                            .formatted(accion, usuario.getUsername()));
        }
    }
}
