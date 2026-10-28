package com.traza.backend.dto.insumo;

import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

/**
 * Columnas 1 y 2 de la pantalla de 3 toques.
 *
 * @param cantidadesFrecuentes    las de compra, para "+ Compre"
 * @param cantidadesUsoFrecuentes las de uso, para "- Use": se compra de cinco
 *                                en cinco y se usa de uno en uno, asi que no
 *                                son las mismas
 */
@Builder
public record InsumoFrecuenteDTO(Long id,
                                 String codigo,
                                 String nombre,
                                 Unidad unidad,
                                 List<CantidadDTO> cantidadesFrecuentes,
                                 List<CantidadDTO> cantidadesUsoFrecuentes) {

    /** Un boton de cantidad: el numero que se manda y el texto que se lee. */
    @Builder
    public record CantidadDTO(BigDecimal valor, String etiqueta) {
    }
}
