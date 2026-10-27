package com.traza.backend.dto.alerta;

import com.traza.backend.dto.movimiento.MovimientoResponseDTO;
import lombok.Builder;

/**
 * @param movimientoCreado false cuando el lote ya estaba cerrado: esa pérdida
 *                         ya se contabilizó al vencer, así que solo se cerró la
 *                         alerta (D30)
 */
@Builder
public record ResultadoAccionDTO(AlertaResponseDTO alerta,
                                 MovimientoResponseDTO movimiento,
                                 boolean movimientoCreado) {
}
