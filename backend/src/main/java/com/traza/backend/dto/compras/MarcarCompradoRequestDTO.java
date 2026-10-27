package com.traza.backend.dto.compras;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class MarcarCompradoRequestDTO {

    @NotEmpty(message = "Hay que marcar al menos un insumo")
    @Valid
    private List<Item> items;

    @Data
    public static class Item {

        @NotNull(message = "El insumo es obligatorio")
        private Long insumoId;

        @NotNull(message = "La cantidad es obligatoria")
        @DecimalMin(value = "0.000", inclusive = false, message = "La cantidad debe ser mayor a 0")
        private BigDecimal cantidad;

        private LocalDate fechaVencimiento;

        @DecimalMin(value = "0.00", message = "El costo no puede ser negativo")
        private BigDecimal costoTotal;
    }
}
