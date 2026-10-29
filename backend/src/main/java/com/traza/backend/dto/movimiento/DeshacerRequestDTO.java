package com.traza.backend.dto.movimiento;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * Lo que devuelve "Deshacer".
 *
 * <p>Va una lista y no un id porque un uso puede repartirse entre varios lotes
 * por FEFO: deshacer solo uno dejaria el stock a medias.
 */
@Data
public class DeshacerRequestDTO {

    @NotEmpty(message = "Hay que decir qué se deshace")
    private List<Long> movimientoIds;
}
