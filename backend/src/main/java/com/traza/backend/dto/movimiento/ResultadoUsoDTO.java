package com.traza.backend.dto.movimiento;

import com.traza.backend.entity.EstadoStock;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un uso puede repartirse entre varios lotes (FEFO), así que devuelve la lista
 * de movimientos y, de paso, cómo queda el insumo: la pantalla lo pinta sin
 * tener que volver a preguntar.
 */
@Builder
public record ResultadoUsoDTO(List<MovimientoResponseDTO> movimientos,
                              BigDecimal stockResultante,
                              EstadoStock estadoResultante) {
}
