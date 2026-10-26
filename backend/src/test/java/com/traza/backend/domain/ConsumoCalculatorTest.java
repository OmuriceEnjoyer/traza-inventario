package com.traza.backend.domain;

import com.traza.backend.domain.ConsumoCalculator.Consumo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;

/** D23: "Cuánto te dura". */
class ConsumoCalculatorTest {

    private static List<BigDecimal> usos(String... cantidades) {
        return java.util.Arrays.stream(cantidades).map(BigDecimal::new).toList();
    }

    private static Consumo calcular(List<BigDecimal> usos, LocalDate primerMovimiento,
                                    String stock, String minimo) {
        return ConsumoCalculator.calcular(usos, primerMovimiento, HOY,
                new BigDecimal(stock), new BigDecimal(minimo));
    }

    @Nested
    @DisplayName("Solo el consumo real cuenta")
    class QueCuenta {

        @Test
        @DisplayName("promedia los usos sobre los días observados")
        void promedioSimple() {
            // 28 kg en 28 días observados = 1 kg/día
            Consumo consumo = calcular(usos("14", "14"), HOY.minusDays(27), "10", "20");

            assertThat(consumo.consumoDiario()).isEqualByComparingTo("1");
            assertThat(consumo.hayDatos()).isTrue();
            assertThat(consumo.diasObservados()).isEqualTo(28);
        }

        @Test
        @DisplayName("la lista de usos que recibe no incluye mermas ni ajustes: son otros tipos")
        void mermasYAjustesNoLlegan() {
            // El servicio filtra por TipoMovimiento.USO; aquí se comprueba que
            // añadir cantidades ajenas cambiaría el resultado, por eso importa.
            Consumo soloUsos = calcular(usos("7", "7"), HOY.minusDays(13), "10", "20");
            Consumo conMermaIncluida = calcular(usos("7", "7", "14"), HOY.minusDays(13), "10", "20");

            assertThat(soloUsos.consumoDiario()).isEqualByComparingTo("1");
            assertThat(conMermaIncluida.consumoDiario())
                    .as("si se colaran las mermas, el consumo se duplicaría")
                    .isEqualByComparingTo("2");
        }
    }

    @Nested
    @DisplayName("Nunca un número inventado (Riesgo 7)")
    class SinDatosSuficientes {

        @Test
        @DisplayName("con menos de 7 días de historia todavía está aprendiendo")
        void pocaHistoria() {
            Consumo consumo = calcular(usos("3", "3", "3"), HOY.minusDays(3), "10", "20");

            assertThat(consumo.diasObservados()).isEqualTo(4);
            assertThat(consumo.hayDatos()).isFalse();
            assertThat(consumo.diasCobertura()).isNull();
            assertThat(consumo.etiqueta()).isEqualTo("Aún estamos aprendiendo cuánto usas");
        }

        @Test
        @DisplayName("con un solo uso tampoco, por mucha historia que haya")
        void unSoloUso() {
            Consumo consumo = calcular(usos("20"), HOY.minusDays(27), "10", "20");

            assertThat(consumo.numeroDeUsos()).isEqualTo(1);
            assertThat(consumo.hayDatos()).isFalse();
        }

        @Test
        @DisplayName("exactamente 7 días observados y 2 usos ya basta")
        void justoEnElUmbral() {
            // El primer movimiento fue hace 6 días: cuenta ese día, son 7.
            Consumo consumo = calcular(usos("7", "7"), HOY.minusDays(6), "10", "20");

            assertThat(consumo.diasObservados()).isEqualTo(7);
            assertThat(consumo.hayDatos()).isTrue();
        }

        @Test
        @DisplayName("sin ningún movimiento no hay nada que promediar")
        void sinMovimientos() {
            Consumo consumo = calcular(List.of(), null, "10", "20");

            assertThat(consumo.hayDatos()).isFalse();
            assertThat(consumo.consumoDiario()).isEqualByComparingTo("0");
        }
    }

    @Nested
    @DisplayName("Días de cobertura y su color")
    class Cobertura {

        /** 2 kg/día: 14 kg repartidos en 7 días observados. */
        private Consumo conStock(String stock) {
            return calcular(usos("7", "7"), HOY.minusDays(6), stock, "20");
        }

        @Test
        @DisplayName("stock 0: se acaba hoy, rojo")
        void stockCero() {
            Consumo consumo = conStock("0");
            assertThat(consumo.diasCobertura()).isZero();
            assertThat(consumo.etiqueta()).isEqualTo("Se acaba hoy");
            assertThat(consumo.nivel()).isEqualTo(FechasUtil.NivelUrgencia.ROJO);
        }

        @Test
        @DisplayName("para 1 día: rojo, y el texto va en singular")
        void unDia() {
            Consumo consumo = conStock("2");
            assertThat(consumo.diasCobertura()).isEqualTo(1);
            assertThat(consumo.etiqueta()).isEqualTo("Te alcanza para 1 día");
            assertThat(consumo.nivel()).isEqualTo(FechasUtil.NivelUrgencia.ROJO);
        }

        @Test
        @DisplayName("para 3 días: ámbar")
        void tresDias() {
            Consumo consumo = conStock("6");
            assertThat(consumo.diasCobertura()).isEqualTo(3);
            assertThat(consumo.nivel()).isEqualTo(FechasUtil.NivelUrgencia.AMBAR);
        }

        @Test
        @DisplayName("para 4 días o más: verde")
        void cuatroDias() {
            Consumo consumo = conStock("8");
            assertThat(consumo.diasCobertura()).isEqualTo(4);
            assertThat(consumo.etiqueta()).isEqualTo("Te alcanza para 4 días");
            assertThat(consumo.nivel()).isEqualTo(FechasUtil.NivelUrgencia.VERDE);
        }

        @Test
        @DisplayName("se redondea hacia abajo: 7 kg a 2 kg/día son 3 días, no 3.5")
        void redondeoHaciaAbajo() {
            assertThat(conStock("7").diasCobertura()).isEqualTo(3);
        }

        @Test
        @DisplayName("minimoCubreDias dice si el mínimo está bien puesto")
        void minimoCubreDias() {
            // Mínimo 20 kg a 2 kg/día = 10 días.
            assertThat(conStock("8").minimoCubreDias()).isEqualTo(10);
        }
    }
}
