package com.traza.backend.dto.insumo;

import com.traza.backend.entity.EstadoStock;
import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Una fila de la tabla Stock. El estado y el nivel se calculan, no se guardan. */
@Builder
public record InsumoResponseDTO(Long id,
                                String codigo,
                                String nombre,
                                Unidad unidad,
                                String unidadEtiqueta,
                                BigDecimal minimo,
                                BigDecimal stockActual,
                                EstadoStock estadoStock,
                                String estadoEtiqueta,
                                int nivelPct,
                                boolean bajoElMinimo,
                                LocalDate proximoVencimiento,
                                BigDecimal costoUnitarioReferencia,
                                boolean activo) {
}
