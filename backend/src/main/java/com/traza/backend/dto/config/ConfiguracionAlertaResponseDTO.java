package com.traza.backend.dto.config;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ConfiguracionAlertaResponseDTO {
    private Long id;
    private String email;
    private boolean recibeAlertas;
}
