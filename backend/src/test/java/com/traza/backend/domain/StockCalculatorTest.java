package com.traza.backend.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.traza.backend.entity.EstadoStock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los dos conceptos de la sección 2.5 se prueban por separado a propósito
 * (Riesgo 6): con los umbrales por defecto coinciden, y lo que se verifica
 * aquí es que siguen siendo correctos cuando dejan de coincidir.
 */
class StockCalculatorTest {

    private static final BigDecimal BAJO = new BigDecimal("0.50");
    private static final BigDecimal POCO = new BigDecimal("1.00");

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Nested
    @DisplayName("calcularEstado: el color de la tabla Stock")
    class CalcularEstado {

        @Test
        @DisplayName("ratio 0.49 es rojo: está por debajo de la mitad del mínimo")
        void ratioJustoDebajoDeMedio() {
            // 9.8 de mínimo 20 = 49 %
            assertThat(StockCalculator.calcularEstado(d("9.8"), d("20"), BAJO, POCO))
                    .isEqualTo(STOCK_BAJO);
        }

        @Test
        @DisplayName("ratio exactamente 0.50 ya es ámbar, no rojo")
        void ratioExactamenteMedio() {
            assertThat(StockCalculator.calcularEstado(d("10"), d("20"), BAJO, POCO))
                    .isEqualTo(QUEDA_POCO);
        }

        @Test
        @DisplayName("ratio 0.99 sigue siendo ámbar")
        void ratioJustoDebajoDelMinimo() {
            assertThat(StockCalculator.calcularEstado(d("19.8"), d("20"), BAJO, POCO))
                    .isEqualTo(QUEDA_POCO);
        }

        @Test
        @DisplayName("ratio exactamente 1.00 ya es verde")
        void ratioExactamenteElMinimo() {
            assertThat(StockCalculator.calcularEstado(d("20"), d("20"), BAJO, POCO))
                    .isEqualTo(BIEN);
        }

        @Test
        @DisplayName("de sobra es verde")
        void ratioPorEncima() {
            assertThat(StockCalculator.calcularEstado(d("30"), d("20"), BAJO, POCO))
                    .isEqualTo(BIEN);
        }

        @Test
        @DisplayName("sin mínimo definido siempre es verde")
        void minimoCero() {
            assertThat(StockCalculator.calcularEstado(BigDecimal.ZERO, BigDecimal.ZERO, BAJO, POCO))
                    .isEqualTo(BIEN);
        }

        @Test
        @DisplayName("reproduce las filas del prototipo: Pollo rojo, Aceite ámbar, Mayonesa verde")
        void filasDelPrototipo() {
            assertThat(StockCalculator.calcularEstado(d("8"), d("20"), BAJO, POCO))
                    .as("Pollo 8 de 20 kg")
                    .isEqualTo(STOCK_BAJO);
            assertThat(StockCalculator.calcularEstado(d("2"), d("3"), BAJO, POCO))
                    .as("Aceite 2 de 3 bidones")
                    .isEqualTo(QUEDA_POCO);
            assertThat(StockCalculator.calcularEstado(d("3"), d("2"), BAJO, POCO))
                    .as("Mayonesa 3 de 2 baldes")
                    .isEqualTo(BIEN);
        }
    }

    @Nested
    @DisplayName("estaBajoElMinimo: lo que manda en alertas y lista de compras")
    class BajoElMinimo {

        @Test
        @DisplayName("19.8 de mínimo 20 está bajo el mínimo")
        void justoDebajo() {
            assertThat(StockCalculator.estaBajoElMinimo(d("19.8"), d("20"))).isTrue();
        }

        @Test
        @DisplayName("estar exactamente en el mínimo no es estar bajo el mínimo")
        void exactamenteElMinimo() {
            assertThat(StockCalculator.estaBajoElMinimo(d("20"), d("20"))).isFalse();
        }

        @Test
        @DisplayName("sin mínimo definido nunca se está bajo el mínimo")
        void minimoCero() {
            assertThat(StockCalculator.estaBajoElMinimo(BigDecimal.ZERO, BigDecimal.ZERO)).isFalse();
        }

        @Test
        @DisplayName("el contador 'Por comprar' del prototipo cuenta Pollo y Aceite, pese a tener colores distintos")
        void contadorPorComprar() {
            assertThat(StockCalculator.estaBajoElMinimo(d("8"), d("20"))).as("Pollo, rojo").isTrue();
            assertThat(StockCalculator.estaBajoElMinimo(d("2"), d("3"))).as("Aceite, ámbar").isTrue();
            assertThat(StockCalculator.estaBajoElMinimo(d("3"), d("2"))).as("Mayonesa, verde").isFalse();
        }

        @Test
        @DisplayName("cantidadParaLlegarAlMinimo es lo que sugiere la lista de compras")
        void cantidadSugerida() {
            assertThat(StockCalculator.cantidadParaLlegarAlMinimo(d("8"), d("20")))
                    .isEqualByComparingTo("12");
            assertThat(StockCalculator.cantidadParaLlegarAlMinimo(d("30"), d("20")))
                    .isEqualByComparingTo("0");
        }
    }

    @Test
    @DisplayName("con umbrales no por defecto, color y 'bajo el mínimo' dejan de coincidir")
    void losDosConceptosDivergen() {
        BigDecimal quedaPocoAlto = new BigDecimal("1.50");

        // 25 de mínimo 20: está POR ENCIMA del mínimo...
        assertThat(StockCalculator.estaBajoElMinimo(d("25"), d("20"))).isFalse();
        // ...pero con el umbral en 1.5 la tabla igual lo pinta ámbar.
        assertThat(StockCalculator.calcularEstado(d("25"), d("20"), BAJO, quedaPocoAlto))
                .isEqualTo(QUEDA_POCO);
    }

    @Nested
    @DisplayName("nivelPct: el largo de la barra")
    class Nivel {

        @Test
        void seCortaEnCien() {
            assertThat(StockCalculator.nivelPct(d("40"), d("20"))).isEqualTo(100);
            assertThat(StockCalculator.nivelPct(d("20"), d("20"))).isEqualTo(100);
        }

        @Test
        void proporcional() {
            assertThat(StockCalculator.nivelPct(d("8"), d("20"))).isEqualTo(40);
            assertThat(StockCalculator.nivelPct(BigDecimal.ZERO, d("20"))).isZero();
        }

        @Test
        void sinMinimoLaBarraEstaLlena() {
            assertThat(StockCalculator.nivelPct(d("5"), BigDecimal.ZERO)).isEqualTo(100);
        }
    }
}
