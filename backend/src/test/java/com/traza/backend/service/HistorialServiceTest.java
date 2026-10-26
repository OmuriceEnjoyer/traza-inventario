package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.*;
import com.traza.backend.repository.CambioRegistroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * E7 #3: el historial debe leerse como una frase ("Fecha de vencimiento:
 * 30/10/2026 → 30/11/2026"), no como un volcado de la entidad.
 */
@ExtendWith(MockitoExtension.class)
class HistorialServiceTest {

    @Mock private CambioRegistroRepository cambioRepository;

    private HistorialService servicio;
    private Empresa empresa;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        usuario = TestDatos.duenio(empresa);
        servicio = new HistorialService(cambioRepository, TestDatos.reloj());
    }

    @SuppressWarnings("unchecked")
    private List<CambioRegistro> grabados() {
        ArgumentCaptor<List<CambioRegistro>> captor = ArgumentCaptor.forClass(List.class);
        verify(cambioRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("graba una fila por campo modificado, no una por operación")
    void unaFilaPorCampo() {
        servicio.edicionDe(TipoEntidad.LOTE, 1L, "L0001", empresa, usuario)
                .campo("Fecha de vencimiento", HOY.plusDays(2), HOY.plusDays(30))
                .campo("Cantidad", new BigDecimal("5"), new BigDecimal("3"))
                .guardar();

        List<CambioRegistro> filas = grabados();
        assertThat(filas).hasSize(2);
        assertThat(filas).extracting(CambioRegistro::getCampo)
                .containsExactly("Fecha de vencimiento", "Cantidad");
    }

    @Test
    @DisplayName("un campo que se 'edita' con el mismo valor no deja rastro")
    void sinCambioNoHayFila() {
        servicio.edicionDe(TipoEntidad.INSUMO, 1L, "0001", empresa, usuario)
                .campo("Nombre", "Pollo", "Pollo")
                .campo("Mínimo", new BigDecimal("20"), new BigDecimal("20.000"))
                .guardar();

        verify(cambioRepository, never()).saveAll(anyList());
    }

    @Test
    @DisplayName("cada fila dice quién, cuándo y de qué a qué")
    void laFilaLlevaTodoLoQuePideE7() {
        servicio.edicionDe(TipoEntidad.LOTE, 7L, "L0007", empresa, usuario)
                .campo("Fecha de vencimiento", HOY.plusDays(2), HOY.plusDays(30))
                .guardar();

        CambioRegistro fila = grabados().get(0);
        assertThat(fila.getUsuario()).isEqualTo(usuario);
        assertThat(fila.getTipoEntidad()).isEqualTo(TipoEntidad.LOTE);
        assertThat(fila.getEntidadCodigo()).isEqualTo("L0007");
        assertThat(fila.getTipoCambio()).isEqualTo(TipoCambio.EDICION);
        assertThat(fila.getValorAnterior()).isEqualTo("12/11/2026");
        assertThat(fila.getValorNuevo()).isEqualTo("10/12/2026");
        assertThat(fila.getFecha()).isEqualTo(HOY.atTime(10, 0));
    }

    @Test
    @DisplayName("las cantidades se muestran sin ceros de relleno")
    void formatoDeCantidades() {
        assertThat(HistorialService.formatear(new BigDecimal("5.000"))).isEqualTo("5");
        assertThat(HistorialService.formatear(new BigDecimal("2.500"))).isEqualTo("2.5");
        assertThat(HistorialService.formatear(null)).isNull();
    }

    @Test
    @DisplayName("la creación deja su propia fila, sin valor anterior")
    void creacion() {
        servicio.registrarCreacion(TipoEntidad.INSUMO, 1L, "0001", empresa, usuario, "Pollo");

        ArgumentCaptor<CambioRegistro> captor = ArgumentCaptor.forClass(CambioRegistro.class);
        verify(cambioRepository).save(captor.capture());
        assertThat(captor.getValue().getTipoCambio()).isEqualTo(TipoCambio.CREACION);
        assertThat(captor.getValue().getValorAnterior()).isNull();
        assertThat(captor.getValue().getValorNuevo()).isEqualTo("Pollo");
    }
}
