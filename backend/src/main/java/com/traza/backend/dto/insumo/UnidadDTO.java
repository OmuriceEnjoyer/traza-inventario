package com.traza.backend.dto.insumo;

import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Una de las 16 unidades (D6) con su texto, para el formulario de "Otro...".
 *
 * <p>Sin esto la pantalla tendria que repetir en TypeScript la tabla de
 * {@link Unidad}, que es justo lo que D6 quiso evitar: dos sitios donde dice
 * como se escribe "bidon" y uno de los dos acaba desactualizado.
 */
@Builder
public record UnidadDTO(String valor, String singular, String plural,
                        List<BigDecimal> cantidadesSugeridas) {

    public static List<UnidadDTO> todas() {
        return Arrays.stream(Unidad.values())
                .map(u -> UnidadDTO.builder()
                        .valor(u.name())
                        .singular(u.getSingular())
                        .plural(u.getPlural())
                        .cantidadesSugeridas(u.getCantidadesSugeridas())
                        .build())
                .toList();
    }
}
