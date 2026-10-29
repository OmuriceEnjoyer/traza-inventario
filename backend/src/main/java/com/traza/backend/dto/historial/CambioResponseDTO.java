package com.traza.backend.dto.historial;

import com.traza.backend.entity.TipoCambio;
import com.traza.backend.entity.TipoEntidad;
import lombok.Builder;

import java.time.LocalDateTime;

/** E7 #3: qué cambió, de qué a qué, qué cuenta lo hizo y cuándo. */
@Builder
public record CambioResponseDTO(Long id,
                                LocalDateTime fecha,
                                String usuario,
                                TipoEntidad tipoEntidad,
                                Long entidadId,
                                String entidadCodigo,
                                TipoCambio tipoCambio,
                                String campo,
                                /**
                                 * La frase que se lee en pantalla: "Registró la compra",
                                 * "Corrigió la fecha de vencimiento: 27/11/2026 → 29/10/2026".
                                 */
                                String resumen,
                                String valorAnterior,
                                String valorNuevo) {
}
