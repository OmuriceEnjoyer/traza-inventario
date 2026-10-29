package com.traza.backend.domain;

import com.traza.backend.TestDatos;
import com.traza.backend.domain.PerdidasCalculator.EventoPerdida;
import com.traza.backend.domain.PerdidasCalculator.Motivo;
import com.traza.backend.domain.PerdidasCalculator.Perdidas;
import com.traza.backend.entity.Unidad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** D25: "Lo que se botó". */
class PerdidasCalculatorTest {

    private static EventoPerdida merma(String insumo, String lote, String cantidad, String valor) {
        return new EventoPerdida(insumo, lote, new BigDecimal(cantidad), Unidad.BALDE,
                new BigDecimal(valor), TestDatos.HOY, Motivo.SE_MALOGRO);
    }

    private static EventoPerdida vencido(String insumo, String lote, String cantidad, String valor) {
        return new EventoPerdida(insumo, lote, new BigDecimal(cantidad), Unidad.BALDE,
                new BigDecimal(valor), TestDatos.HOY, Motivo.VENCIO);
    }

    @Test
    @DisplayName("suma lo botado a mano y lo que sobró al vencer")
    void sumaLasDosFuentes() {
        Perdidas perdidas = PerdidasCalculator.calcular(
                List.of(merma("Crema de ají", "L0001", "2", "30.00"),
                        vencido("Culantro", "L0002", "1", "15.00")),
                List.of());

        assertThat(perdidas.total()).isEqualByComparingTo("45.00");
        assertThat(perdidas.items()).hasSize(2);
        assertThat(perdidas.huboPerdidas()).isTrue();
    }

    @Test
    @DisplayName("sin pérdidas el total es 0, no null: el mensaje lo pone la UI")
    void sinPerdidasTotalCero() {
        Perdidas perdidas = PerdidasCalculator.calcular(List.of(), List.of());

        assertThat(perdidas.total()).isEqualByComparingTo("0.00");
        assertThat(perdidas.total()).isNotNull();
        assertThat(perdidas.items()).isEmpty();
        assertThat(perdidas.huboPerdidas()).isFalse();
    }

    @Test
    @DisplayName("compara con los 7 días anteriores")
    void comparaConLaSemanaAnterior() {
        Perdidas perdidas = PerdidasCalculator.calcular(
                List.of(merma("Crema de ají", "L0001", "2", "45.00")),
                List.of(merma("Crema de ají", "L0000", "4", "80.00")));

        assertThat(perdidas.total()).isEqualByComparingTo("45.00");
        assertThat(perdidas.semanaAnterior()).isEqualByComparingTo("80.00");
        assertThat(perdidas.diferenciaConSemanaAnterior())
                .as("se botó menos que la semana pasada")
                .isEqualByComparingTo("-35.00");
    }

    @Test
    @DisplayName("D17: un lote vencido y luego mermado aporta un solo evento")
    void loteVencidoYLuegoMermadoCuentaUnaVez() {
        // Al vencer se congeló la pérdida; la merma posterior no generó
        // movimiento (MovimientoService la ignora), así que aquí solo llega
        // el evento del vencimiento.
        Perdidas perdidas = PerdidasCalculator.calcular(
                List.of(vencido("Crema de ají", "L0001", "2", "30.00")),
                List.of());

        assertThat(perdidas.items()).hasSize(1);
        assertThat(perdidas.total()).isEqualByComparingTo("30.00");
    }

    @Test
    @DisplayName("un lote mermado a medias y vencido después sí aporta dos eventos: son dos pérdidas")
    void mermaParcialYVencimientoSonDosEventos() {
        Perdidas perdidas = PerdidasCalculator.calcular(
                List.of(merma("Crema de ají", "L0001", "1", "15.00"),
                        vencido("Crema de ají", "L0001", "4", "60.00")),
                List.of());

        assertThat(perdidas.items())
                .as("el mismo lote, dos pérdidas distintas en momentos distintos")
                .hasSize(2);
        assertThat(perdidas.total()).isEqualByComparingTo("75.00");
    }

    @Test
    @DisplayName("cada ítem se describe en palabras, con su unidad bien pluralizada")
    void descripcionLegible() {
        assertThat(merma("Crema de ají", "L0001", "2", "30.00").descripcion())
                .isEqualTo("2 baldes de Crema de ají");
        assertThat(merma("Crema de ají", "L0001", "1", "15.00").descripcion())
                .isEqualTo("1 balde de Crema de ají");
    }

    @Test
    @DisplayName("el motivo se lee tal cual en pantalla")
    void motivos() {
        assertThat(Motivo.SE_MALOGRO.getTexto()).isEqualTo("Se malogró");
        assertThat(Motivo.VENCIO.getTexto()).isEqualTo("Venció sin usarse");
    }

    @Test
    @DisplayName("los eventos salen del mas reciente al mas antiguo")
    void losEventosVanPorFecha() {
        EventoPerdida viejo = new EventoPerdida("Crema de ají", "L0001", new BigDecimal("1"),
                Unidad.BALDE, new BigDecimal("15.00"), TestDatos.HOY.minusDays(5),
                Motivo.SE_MALOGRO);
        EventoPerdida nuevo = new EventoPerdida("Crema de ají", "L0001", new BigDecimal("2"),
                Unidad.BALDE, new BigDecimal("30.00"), TestDatos.HOY.minusDays(1),
                Motivo.VENCIO);

        Perdidas perdidas = PerdidasCalculator.calcular(List.of(viejo, nuevo), List.of());

        assertThat(perdidas.items())
                .as("el mismo lote sale dos veces (D30); la fecha es lo que las distingue")
                .extracting(EventoPerdida::fecha)
                .containsExactly(TestDatos.HOY.minusDays(1), TestDatos.HOY.minusDays(5));
    }
}
