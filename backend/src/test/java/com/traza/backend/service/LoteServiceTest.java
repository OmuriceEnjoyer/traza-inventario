package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.*;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoteServiceTest {

    @Mock private LoteRepository loteRepository;
    @Mock private MovimientoRepository movimientoRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private MovimientoService movimientoService;
    @Mock private AlertaService alertaService;
    @Mock private HistorialService historialService;
    @Mock private HistorialService.Edicion edicion;
    @Mock private StockService stockService;
    @Mock private InsumoService insumoService;

    private LoteService servicio;
    private Empresa empresa;
    private Insumo pollo;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        pollo = TestDatos.insumo(empresa);
        usuario = TestDatos.duenio(empresa);
        servicio = new LoteService(loteRepository, movimientoRepository, empresaRepository,
                movimientoService, alertaService, historialService, stockService, insumoService,
                TestDatos.reloj());

        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
        when(empresaRepository.findByIdParaCodigo(anyLong())).thenReturn(Optional.of(empresa));
        when(historialService.edicionDe(any(), any(), any(), any(), any())).thenReturn(edicion);
        when(edicion.campo(any(), any(), any())).thenReturn(edicion);
        when(stockService.configuracionDe(anyLong()))
                .thenReturn(ConfiguracionAlertaEmpresa.builder().build());
        when(stockService.stockDe(any())).thenReturn(BigDecimal.ZERO);
    }

    @Nested
    @DisplayName("D21: corregir la fecha de vencimiento también corrige los avisos")
    class ReevaluarAlEditarLaFecha {

        @Test
        @DisplayName("alejar la fecha fuera de la ventana reevalúa las alertas del lote")
        void alejarLaFecha() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(2));
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, null, HOY.plusDays(60), null, usuario);

            assertThat(lote.getFechaVencimiento()).isEqualTo(HOY.plusDays(60));
            verify(alertaService).reevaluarPorCambioDeFecha(eq(lote), anyInt(), eq(HOY), any());
        }

        @Test
        @DisplayName("un lote vencido por un error de tipeo vuelve a vigente y su cantidad regresa al stock")
        void loteVencidoPorErrorDeTipeo() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            lote.cerrar(EstadoLote.VENCIDO, HOY.atStartOfDay());
            assertThat(lote.getCantidadRestante()).as("al vencer la cantidad se va a 0")
                    .isEqualByComparingTo("0");
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, null, HOY.plusDays(30), null, usuario);

            assertThat(lote.getEstado()).isEqualTo(EstadoLote.VIGENTE);
            assertThat(lote.getCantidadRestante())
                    .as("los 5 kg vuelven a contar")
                    .isEqualByComparingTo("5");
            assertThat(lote.sumaAlStock(HOY)).isTrue();
        }

        @Test
        @DisplayName("al reabrirlo se revierte también la pérdida congelada (D30)")
        void alReabrirSeRevierteLaPerdida() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            lote.cerrar(EstadoLote.VENCIDO, HOY.atStartOfDay());
            assertThat(lote.getValorPerdido()).isEqualByComparingTo("50.00");
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, null, HOY.plusDays(30), null, usuario);

            assertThat(lote.getValorPerdido()).isNull();
            assertThat(lote.getCantidadPerdida()).isNull();
            assertThat(lote.getFechaCierre()).isNull();
        }

        @Test
        @DisplayName("corregir la fecha a una pasada NO revive el lote")
        void fechaCorregidaSigueVencida() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(5));
            lote.cerrar(EstadoLote.VENCIDO, HOY.atStartOfDay());
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, null, HOY.minusDays(2), null, usuario);

            assertThat(lote.getEstado()).isEqualTo(EstadoLote.VENCIDO);
            assertThat(lote.getValorPerdido()).isNotNull();
        }

        @Test
        @DisplayName("cambiar la cantidad deja su ajuste además de la fila de historial (E7 #1)")
        void cambiarCantidadDejaAjuste() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(10));
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, new BigDecimal("3"), null, null, usuario);

            verify(movimientoService).registrarAjuste(eq(lote), argThat(v -> v.compareTo(new BigDecimal("5")) == 0),
                    argThat(v -> v.compareTo(new BigDecimal("3")) == 0), eq(usuario), any());
            verify(edicion).campo(eq("Cantidad"), any(), any());
        }

        @Test
        @DisplayName("editar sin cambiar la fecha no toca las alertas")
        void sinCambioDeFechaNoReevalua() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(10));
            when(loteRepository.findByIdAndEmpresaId(1L, empresa.getId())).thenReturn(Optional.of(lote));

            servicio.editar(1L, null, null, new BigDecimal("99.00"), usuario);

            verify(alertaService, never()).reevaluarPorCambioDeFecha(any(), anyInt(), any(), any());
        }
    }

    @Nested
    @DisplayName("cerrarVencidos: congela la pérdida y expira los avisos")
    class CerrarVencidos {

        @Test
        @DisplayName("un lote pasado de fecha queda VENCIDO con su pérdida congelada")
        void congelaLaPerdida() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            when(loteRepository.vencidosSinCerrar(HOY)).thenReturn(List.of(lote));

            int cerrados = servicio.cerrarVencidos(HOY);

            assertThat(cerrados).isEqualTo(1);
            assertThat(lote.getEstado()).isEqualTo(EstadoLote.VENCIDO);
            assertThat(lote.getCantidadPerdida()).isEqualByComparingTo("5");
            assertThat(lote.getValorPerdido()).isEqualByComparingTo("50.00");
            assertThat(lote.getFechaCierre()).isNotNull();
        }

        @Test
        @DisplayName("congela con lo que quedaba, no con lo que se compró")
        void congelaSoloElResto() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            lote.setCantidadRestante(new BigDecimal("2"));  // ya se usaron 3
            when(loteRepository.vencidosSinCerrar(HOY)).thenReturn(List.of(lote));

            servicio.cerrarVencidos(HOY);

            assertThat(lote.getValorPerdido())
                    .as("solo se pierden los 2 kg que sobraron")
                    .isEqualByComparingTo("20.00");
        }

        @Test
        @DisplayName("expira la alerta de 'vence pronto' que nadie tocó")
        void expiraLasAlertas() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            when(loteRepository.vencidosSinCerrar(HOY)).thenReturn(List.of(lote));

            servicio.cerrarVencidos(HOY);

            verify(alertaService).expirarAlertasDeLote(eq(lote), any(LocalDateTime.class));
            verify(alertaService).crearVencido(eq(lote), eq(HOY));
        }

        @Test
        @DisplayName("no toca los que vencen hoy ni los que no vencen: eso lo filtra la consulta")
        void noTocaLosVigentes() {
            when(loteRepository.vencidosSinCerrar(HOY)).thenReturn(List.of());

            assertThat(servicio.cerrarVencidos(HOY)).isZero();
            verify(alertaService, never()).expirarAlertasDeLote(any(), any());
        }
    }

    @Nested
    @DisplayName("El stock no espera al proceso diario (D2)")
    class StockIndependienteDelJob {

        @Test
        @DisplayName("un lote vencido ayer y todavía marcado VIGENTE no suma")
        void vencidoAyerSinCerrarNoSuma() {
            Lote rezagado = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));

            assertThat(rezagado.getEstado()).isEqualTo(EstadoLote.VIGENTE);
            assertThat(rezagado.sumaAlStock(HOY))
                    .as("aunque el job no haya corrido, no se puede cocinar con eso")
                    .isFalse();
        }

        @Test
        @DisplayName("un lote que vence hoy todavía suma; deja de sumar mañana")
        void venceHoyTodaviaSuma() {
            Lote hoyMismo = TestDatos.lote(pollo, 1L, "5", HOY);

            assertThat(hoyMismo.sumaAlStock(HOY)).isTrue();
            assertThat(hoyMismo.sumaAlStock(HOY.plusDays(1))).isFalse();
        }

        @Test
        @DisplayName("un lote sin vencimiento siempre suma")
        void sinVencimientoSiempreSuma() {
            Lote noPerecible = TestDatos.lote(pollo, 1L, "5", null);

            assertThat(noPerecible.sumaAlStock(HOY)).isTrue();
            assertThat(noPerecible.sumaAlStock(HOY.plusYears(5))).isTrue();
        }

        @Test
        @DisplayName("un lote mermado o agotado no suma aunque no haya vencido")
        void cerradosNoSuman() {
            Lote mermado = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(30));
            mermado.cerrar(EstadoLote.MERMADO, HOY.atTime(10, 0));
            Lote agotado = TestDatos.lote(pollo, 2L, "5", HOY.plusDays(30));
            agotado.cerrar(EstadoLote.AGOTADO, HOY.atTime(10, 0));

            assertThat(mermado.sumaAlStock(HOY)).isFalse();
            assertThat(agotado.sumaAlStock(HOY)).isFalse();
        }
    }

    @Test
    @DisplayName("registrar una compra crea el lote con su código correlativo y su movimiento")
    void registrarCompra() {
        Lote lote = servicio.registrarCompra(pollo, new BigDecimal("12"), HOY.plusDays(30),
                new BigDecimal("120.00"), null, usuario);

        assertThat(lote.getCodigo()).isEqualTo("L0001");
        assertThat(lote.getCantidadRestante()).isEqualByComparingTo("12");
        assertThat(lote.getFechaRegistro()).isEqualTo(HOY);
        assertThat(empresa.getSiguienteCodigoLote()).as("el contador avanza").isEqualTo(2);
        verify(movimientoService).registrarCompra(eq(lote), eq(usuario), any(LocalDateTime.class));
    }
}
