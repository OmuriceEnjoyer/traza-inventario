package com.traza.backend.dto.compras;

import com.traza.backend.entity.Unidad;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * "Para tu próxima compra" (D22). No hay métricas contrafactuales: solo lo que
 * pasó y qué hacer con eso.
 *
 * <p>D26 (cuánto se gastó en compras) no está: es opcional y queda para F5.
 */
@Builder
public record ResumenComprasDTO(List<CoberturaDTO> cobertura,
                                List<SobrecompraDTO> compraDeMas,
                                BotadoDTO botado) {

    /** "Cuánto te dura" (D23). Sin datos, los números van en null y hayDatos es false. */
    @Builder
    public record CoberturaDTO(Long insumoId,
                               String codigo,
                               String nombre,
                               Unidad unidad,
                               BigDecimal stock,
                               String stockEtiqueta,
                               BigDecimal consumoDiario,
                               /** "usas ~4 kg al dia"; null cuando no hay datos. */
                               String consumoEtiqueta,
                               Integer diasCobertura,
                               Integer minimoCubreDias,
                               /** "Tu minimo de 20 kg te cubre 5 dias"; null sin datos. */
                               String minimoCubreEtiqueta,
                               boolean hayDatos,
                               String etiqueta,
                               String nivel) {
    }

    /** "Qué estás comprando de más" (D24). */
    @Builder
    public record SobrecompraDTO(Long insumoId,
                                 String codigo,
                                 String nombre,
                                 Unidad unidad,
                                 int lotesPerdidos,
                                 int lotesCerrados,
                                 BigDecimal cantidadPerdida,
                                 /** "se botaron 2 de los ultimos 5 baldes". */
                                 String resumenEtiqueta,
                                 BigDecimal compraTipica,
                                 BigDecimal compraSugerida,
                                 /**
                                  * "prueba comprando 3 baldes", o el aviso de
                                  * "usala primero" cuando no hay consumo con
                                  * el que sugerir una cantidad (D24).
                                  */
                                 String sugerenciaEtiqueta) {
    }

    /**
     * "Lo que se botó" (D25).
     *
     * @param total          en soles; <strong>null</strong> para el encargado (D27).
     *                       Sin pérdidas es 0, nunca null por esa razón.
     * @param semanaAnterior la misma cifra sobre los 7 días previos
     */
    @Builder
    public record BotadoDTO(LocalDate desde,
                            LocalDate hasta,
                            BigDecimal total,
                            BigDecimal semanaAnterior,
                            List<ItemBotadoDTO> items) {
    }

    /**
     * Una pérdida concreta, no un lote: con D30 un mismo lote puede aparecer
     * dos veces (mermado a medias y después vencido), así que loteId no es
     * clave única y por eso va también un id propio del evento.
     */
    @Builder
    public record ItemBotadoDTO(int id,
                                /** El dia de la perdida, para no confundir dos eventos del mismo lote. */
                                LocalDate fecha,
                                /** "lun 26 oct". */
                                String fechaEtiqueta,
                                Long loteId,
                                String loteCodigo,
                                String insumoNombre,
                                BigDecimal cantidad,
                                /** Ya pluralizada: "2 baldes". */
                                String cantidadEtiqueta,
                                Unidad unidad,
                                String motivo) {
    }
}
