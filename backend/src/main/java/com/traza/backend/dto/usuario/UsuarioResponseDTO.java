package com.traza.backend.dto.usuario;

import com.traza.backend.entity.Role;
import lombok.Builder;

@Builder
public record UsuarioResponseDTO(Long id,
                                 String username,
                                 String nombre,
                                 String email,
                                 Role role,
                                 String rolEtiqueta,
                                 boolean enabled) {
}
