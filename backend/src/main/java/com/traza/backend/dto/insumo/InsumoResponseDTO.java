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
                                BigDecimal minimo,
                                /** Ya pluralizada: "20 kg". */
                                String minimoEtiqueta,
                                BigDecimal stockActual,
                                /** Ya pluralizada: "8 kg". */
                                String hayEtiqueta,
                                EstadoStock estadoStock,
                                String estadoEtiqueta,
                                int nivelPct,
                                boolean bajoElMinimo,
                                LocalDate proximoVencimiento,
                                BigDecimal costoUnitarioReferencia,
                                boolean activo) {
}
