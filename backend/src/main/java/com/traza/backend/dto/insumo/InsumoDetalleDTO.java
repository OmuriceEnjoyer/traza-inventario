package com.traza.backend.dto.insumo;

import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.dto.movimiento.MovimientoResponseDTO;
import lombok.Builder;

import java.util.List;

@Builder
public record InsumoDetalleDTO(InsumoResponseDTO insumo,
                               List<LoteResponseDTO> lotes,
                               List<MovimientoResponseDTO> ultimosMovimientos) {
}
