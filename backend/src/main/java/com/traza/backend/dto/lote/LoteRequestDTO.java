package com.traza.backend.dto.lote;

import com.traza.backend.dto.insumo.InsumoRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LoteRequestDTO {

    /** Uno de los dos: el insumo que ya existe... */
    private Long insumoId;

    /**
     * ...o uno que se crea con la compra, en la misma transaccion (D39). Asi
     * cancelar el registro no deja un insumo suelto sin stock ni compras.
     */
    @Valid
    private InsumoRequestDTO insumoNuevo;

    @NotNull(message = "La cantidad es obligatoria")
    @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
    private BigDecimal cantidad;

    /** Nulo en los no perecibles. */
    private LocalDate fechaVencimiento;

    @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
    private BigDecimal costoTotal;

    /** Por defecto hoy; editable (E7 #1). */
    private LocalDate fechaRegistro;
}
