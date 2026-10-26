package com.traza.backend.domain;

import com.traza.backend.domain.ConsumoCalculator.Consumo;
import com.traza.backend.domain.SobrecompraCalculator.LoteCerrado;
import com.traza.backend.domain.SobrecompraCalculator.Sobrecompra;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** D24: "Qué estás comprando de más". */
class SobrecompraCalculatorTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    /** Un lote que se perdió entero por vencimiento. */
    private static LoteCerrado perdido(String cantidad) {
        return new LoteCerrado(d(cantidad), d(cantidad), BigDecimal.ZERO, true);
    }

    /** Un lote que se usó entero: se compró y se gastó. */
    private static LoteCerrado aprovechado(String cantidad) {
        return new LoteCerrado(d(cantidad), BigDecimal.ZERO, BigDecimal.ZERO, false);
    }

    /** Consumo con datos: 1 balde al día. */
    private static Consumo conConsumo(String diario) {
        return new Consumo(d(diario), true, 28, 10, 3, 2);
    }

    private static Consumo sinDatos() {
        return new Consumo(BigDecimal.ZERO, false, 3, 1, null, null);
    }

    @Test
    @DisplayName("2 de 5 baldes perdidos (40 %) pasa el umbral y aparece")
    void superaElUmbral() {
        List<LoteCerrado> lotes = List.of(
                perdido("1"), perdido("1"),
                aprovechado("1"), aprovechado("1"), aprovechado("1"));

        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("1"), conConsumo("0.1"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().cantidadPerdida()).isEqualByComparingTo("2");
        assertThat(resultado.get().cantidadComprada()).isEqualByComparingTo("5");
        assertThat(resultado.get().lotesPerdidos()).isEqualTo(2);
        assertThat(resultado.get().lotesCerrados()).isEqualTo(5);
    }

    @Test
    @DisplayName("un 10 % de pérdida no aparece: es ruido, no un problema de compra")
    void noLlegaAlUmbral() {
        List<LoteCerrado> lotes = List.of(
                new LoteCerrado(d("10"), d("1"), BigDecimal.ZERO, true),
                aprovechado("90"));

        assertThat(SobrecompraCalculator.evaluar(lotes, d("10"), d("50"), conConsumo("1")))
                .isEmpty();
    }

    @Test
    @DisplayName("sin ningún lote perdido no aparece, aunque haya lotes cerrados")
    void sinPerdidas() {
        List<LoteCerrado> lotes = List.of(aprovechado("5"), aprovechado("5"));

        assertThat(SobrecompraCalculator.evaluar(lotes, d("10"), d("5"), conConsumo("1")))
                .isEmpty();
    }

    @Test
    @DisplayName("lo mermado a mano cuenta igual que lo vencido")
    void laMermaTambienCuenta() {
        // 5 baldes comprados; 2 se botaron a mano sobre un lote que luego se agotó.
        List<LoteCerrado> lotes = List.of(
                new LoteCerrado(d("5"), BigDecimal.ZERO, d("2"), true));

        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("5"), conConsumo("0.1"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().cantidadPerdida()).isEqualByComparingTo("2");
    }

    @Test
    @DisplayName("un lote mermado a medias y vencido después suma las dos pérdidas, cada una una vez")
    void mermaYVencimientoEnElMismoLote() {
        // Se compraron 5: se botó 1 a mano y los otros 4 se vencieron.
        List<LoteCerrado> lotes = List.of(new LoteCerrado(d("5"), d("4"), d("1"), true));

        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("5"), conConsumo("0.1"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().cantidadPerdida())
                .as("1 botado + 4 vencidos, sin contar nada dos veces")
                .isEqualByComparingTo("5");
    }

    @Test
    @DisplayName("la sugerencia sale solo si es menor que lo que ya se compra")
    void sugerenciaMenorQueLaCompraTipica() {
        List<LoteCerrado> lotes = List.of(perdido("2"), aprovechado("3"));

        // 0.3 baldes/día x 10 días de vida útil = 3 baldes, frente a los 5 habituales.
        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("5"), conConsumo("0.3"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().haySugerencia()).isTrue();
        assertThat(resultado.get().compraSugerida()).isEqualByComparingTo("3");
    }

    @Test
    @DisplayName("si la sugerencia saldría igual o mayor que lo habitual, no se sugiere nada")
    void sugerenciaQueNoArreglaNada() {
        List<LoteCerrado> lotes = List.of(perdido("2"), aprovechado("3"));

        // 1 balde/día x 10 días = 10, más que los 5 que ya compra: callarse es mejor.
        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("5"), conConsumo("1"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().haySugerencia()).isFalse();
        assertThat(resultado.get().compraSugerida()).isNull();
    }

    @Test
    @DisplayName("sin datos de consumo solo se informa lo perdido, sin sugerir cantidad")
    void sinConsumoNoHaySugerencia() {
        List<LoteCerrado> lotes = List.of(perdido("2"), aprovechado("3"));

        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, d("10"), d("5"), sinDatos());

        assertThat(resultado).isPresent();
        assertThat(resultado.get().haySugerencia()).isFalse();
    }

    @Test
    @DisplayName("sin vida útil conocida tampoco se sugiere: no se sabe cuánto aguanta")
    void sinVidaUtil() {
        List<LoteCerrado> lotes = List.of(perdido("2"), aprovechado("3"));

        Optional<Sobrecompra> resultado = SobrecompraCalculator.evaluar(
                lotes, null, d("5"), conConsumo("0.3"));

        assertThat(resultado).isPresent();
        assertThat(resultado.get().haySugerencia()).isFalse();
    }
}
