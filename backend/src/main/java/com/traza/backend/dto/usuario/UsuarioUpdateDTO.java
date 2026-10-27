package com.traza.backend.dto.usuario;

import com.traza.backend.entity.Role;
import lombok.Data;

/** Los dos campos son opcionales: se cambia lo que venga. */
@Data
public class UsuarioUpdateDTO {
    private Role role;
    private Boolean enabled;
}
