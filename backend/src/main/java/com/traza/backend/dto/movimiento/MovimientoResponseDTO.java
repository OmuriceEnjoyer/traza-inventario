package com.traza.backend.dto.movimiento;

import com.traza.backend.entity.TipoMovimiento;
import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
public record MovimientoResponseDTO(Long id,
                                    TipoMovimiento tipo,
                                    boolean esEntrada,
                                    Long insumoId,
                                    String insumoNombre,
                                    Unidad unidad,
                                    Long loteId,
                                    String loteCodigo,
                                    BigDecimal cantidad,
                                    BigDecimal valorizado,
                                    String usuario,
                                    Long alertaOrigenId,
                                    LocalDateTime fecha,
                                    String nota) {
}
