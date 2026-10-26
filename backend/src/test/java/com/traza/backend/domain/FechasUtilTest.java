package com.traza.backend.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;

import static com.traza.backend.domain.FechasUtil.NivelUrgencia.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Las etiquetas de la sección 2.6, tal como se leen en el prototipo. Todas
 * contra un reloj fijo: ninguna prueba depende del día en que se ejecute.
 */
class FechasUtilTest {

    /** Un martes cualquiera, fijo. */
    private static final LocalDate HOY = LocalDate.of(2026, 11, 10);
    private static final int DIAS_AVISO = 7;

    @Test
    @DisplayName("el reloj de la aplicación está en America/Lima")
    void relojEnLima() {
        Clock clock = Clock.system(com.traza.backend.config.ClockConfig.ZONA_LIMA);
        assertThat(clock.getZone().getId()).isEqualTo("America/Lima");
    }

    @Test
    @DisplayName("ya vencido: 'Venció hace N días', rojo")
    void yaVencido() {
        assertThat(FechasUtil.etiquetaVencimiento(HOY.minusDays(3), HOY))
                .isEqualTo("Venció hace 3 días");
        assertThat(FechasUtil.etiquetaVencimiento(HOY.minusDays(1), HOY))
                .isEqualTo("Venció hace 1 día");
        assertThat(FechasUtil.nivelVencimiento(HOY.minusDays(3), HOY, DIAS_AVISO)).isEqualTo(ROJO);
    }

    @Test
    @DisplayName("vence hoy: rojo")
    void venceHoy() {
        assertThat(FechasUtil.etiquetaVencimiento(HOY, HOY)).isEqualTo("Vence hoy");
        assertThat(FechasUtil.nivelVencimiento(HOY, HOY, DIAS_AVISO)).isEqualTo(ROJO);
        assertThat(FechasUtil.diasParaVencer(HOY, HOY)).isZero();
    }

    @Test
    @DisplayName("vence mañana: rojo, no ámbar")
    void venceManana() {
        assertThat(FechasUtil.etiquetaVencimiento(HOY.plusDays(1), HOY)).isEqualTo("Vence mañana");
        assertThat(FechasUtil.nivelVencimiento(HOY.plusDays(1), HOY, DIAS_AVISO)).isEqualTo(ROJO);
    }

    @Test
    @DisplayName("dentro de la ventana de aviso: 'En N días', ámbar")
    void dentroDeLaVentana() {
        assertThat(FechasUtil.etiquetaVencimiento(HOY.plusDays(4), HOY)).isEqualTo("En 4 días");
        assertThat(FechasUtil.nivelVencimiento(HOY.plusDays(4), HOY, DIAS_AVISO)).isEqualTo(AMBAR);
        assertThat(FechasUtil.nivelVencimiento(HOY.plusDays(7), HOY, DIAS_AVISO))
                .as("el día 7 todavía es ámbar")
                .isEqualTo(AMBAR);
    }

    @Test
    @DisplayName("fuera de la ventana de aviso: verde")
    void fueraDeLaVentana() {
        assertThat(FechasUtil.etiquetaVencimiento(HOY.plusDays(20), HOY)).isEqualTo("En 20 días");
        assertThat(FechasUtil.nivelVencimiento(HOY.plusDays(8), HOY, DIAS_AVISO)).isEqualTo(VERDE);
    }

    @Test
    @DisplayName("un no perecible no vence y no tiene color")
    void noVence() {
        assertThat(FechasUtil.etiquetaVencimiento(null, HOY)).isEqualTo("No vence");
        assertThat(FechasUtil.nivelVencimiento(null, HOY, DIAS_AVISO)).isEqualTo(NEUTRO);
        assertThat(FechasUtil.diasParaVencer(null, HOY)).isNull();
    }
}
