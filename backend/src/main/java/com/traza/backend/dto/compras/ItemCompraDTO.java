package com.traza.backend.dto.compras;

import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;

/** Una línea de "Qué comprar para volver a tu mínimo". */
@Builder
public record ItemCompraDTO(Long insumoId,
                            String codigo,
                            String nombre,
                            Unidad unidad,
                            BigDecimal hay,
                            BigDecimal minimo,
                            BigDecimal comprar,
                            Integer diasCobertura,
                            String etiquetaCobertura) {
}
