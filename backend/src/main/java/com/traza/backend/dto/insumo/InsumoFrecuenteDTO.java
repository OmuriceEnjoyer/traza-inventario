package com.traza.backend.dto.insumo;

import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

/** Columnas 1 y 2 de la pantalla de 3 toques. */
@Builder
public record InsumoFrecuenteDTO(Long id,
                                 String codigo,
                                 String nombre,
                                 Unidad unidad,
                                 List<BigDecimal> cantidadesFrecuentes) {
}
