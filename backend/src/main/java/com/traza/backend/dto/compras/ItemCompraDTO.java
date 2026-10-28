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
                            /** Ya pluralizada: "8 kg". */
                            String hayEtiqueta,
                            BigDecimal minimo,
                            String minimoEtiqueta,
                            BigDecimal comprar,
                            /** Lo que dice el boton del prototipo: "Comprar 12 kg". */
                            String comprarEtiqueta,
                            Integer diasCobertura,
                            String etiquetaCobertura) {
}
