package com.traza.backend.dto.insumo;

import com.traza.backend.entity.Unidad;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InsumoRequestDTO {

    @NotBlank(message = "El nombre del insumo es obligatorio")
    @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
    private String nombre;

    @NotNull(message = "La unidad es obligatoria")
    private Unidad unidad;

    @NotNull(message = "El mínimo es obligatorio")
    @DecimalMin(value = "0.000", message = "El mínimo no puede ser negativo")
    private BigDecimal minimo;

    /** D16: sin esto, las cifras en soles de Compras saldrían en 0 sin explicación. */
    @NotNull(message = "El costo unitario de referencia es obligatorio")
    @DecimalMin(value = "0.00", inclusive = false,
            message = "El costo unitario de referencia debe ser mayor a 0")
    private BigDecimal costoUnitarioReferencia;
}
