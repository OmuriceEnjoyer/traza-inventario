package com.traza.backend.dto.inicio;

import com.traza.backend.dto.lote.LoteResponseDTO;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

/**
 * Los 3 contadores cuentan <strong>insumos</strong> (D5). El segundo se llama
 * "Por comprar" y no "Stock bajo" (D13), para no chocar con el estado rojo de
 * la tabla de Stock, que usa otro cálculo.
 */
@Builder
public record InicioResponseDTO(LocalDate fecha,
                                int vencenEstaSemana,
                                int porComprar,
                                /** De los "por comprar", los que están en cero (D41). */
                                int agotados,
                                int todoBien,
                                List<LoteResponseDTO> vencePrimero,
                                int totalPorVencer) {
}
