package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.domain.PerdidasCalculator.Motivo;
import com.traza.backend.entity.*;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import com.traza.backend.service.ResumenComprasService.ResumenCompras;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ResumenComprasServiceTest {

    @Mock private InsumoService insumoService;
    @Mock private StockService stockService;
    @Mock private MovimientoRepository movimientoRepository;
    @Mock private LoteRepository loteRepository;

    private ResumenComprasService servicio;
    private Empresa empresa;
    private Insumo crema;
    private Usuario duenio;
    private Usuario encargado;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        crema = TestDatos.insumo(empresa, 20L, "Crema de ají", Unidad.BALDE, "2", "15.00");
        duenio = TestDatos.duenio(empresa);
        encargado = TestDatos.encargado(empresa);

        servicio = new ResumenComprasService(insumoService, stockService,
                movimientoRepository, loteRepository, TestDatos.reloj());

        when(insumoService.activosDe(anyLong())).thenReturn(List.of(crema));
        when(stockService.stockPorInsumo(anyLong()))
                .thenReturn(Map.of(crema.getId(), new BigDecimal("3")));
        when(movimientoRepository.findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(anyLong(), any(), any(), any()))
                .thenReturn(List.of());
        when(movimientoRepository.primerMovimientoPorInsumo(anyLong())).thenReturn(List.of());
        when(loteRepository.cerradosEntre(anyLong(), any(), any())).thenReturn(List.of());
        when(loteRepository.findByEmpresaId(anyLong())).thenReturn(List.of());
    }

    /** Un lote que venció con 2 baldes sin usar, hace 3 días. */
    private Lote loteVencidoHaceDias(int dias, String cantidad) {
        Lote lote = TestDatos.lote(crema, 1L, cantidad, HOY.minusDays(dias));
        lote.cerrar(EstadoLote.VENCIDO, HOY.minusDays(dias).atTime(0, 5));
        return lote;
    }

    @Nested
    @DisplayName("D25: lo que se botó, con su ventana de 7 días")
    class LoQueSeBoto {

        @Test
        @DisplayName("suma el valor congelado de los lotes vencidos dentro de la ventana")
        void sumaLotesVencidos() {
            Lote vencido = loteVencidoHaceDias(3, "2");
            when(loteRepository.cerradosEntre(anyLong(), any(), any())).thenReturn(List.of(vencido));

            ResumenCompras resumen = servicio.generar(duenio);

            assertThat(resumen.total()).isEqualByComparingTo("30.00");
            assertThat(resumen.itemsBotados()).hasSize(1);
            assertThat(resumen.itemsBotados().get(0).motivo()).isEqualTo(Motivo.VENCIO);
        }

        @Test
        @DisplayName("suma también las mermas registradas a mano")
        void sumaMermas() {
            Lote lote = TestDatos.lote(crema, 2L, "5", HOY.plusDays(10));
            when(movimientoRepository.findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(
                    anyLong(), eq(TipoMovimiento.MERMA), any(), any()))
                    .thenReturn(List.of(TestDatos.movimiento(crema, lote, TipoMovimiento.MERMA,
                            "1", "15.00", HOY.minusDays(2).atTime(12, 0))));

            ResumenCompras resumen = servicio.generar(duenio);

            assertThat(resumen.total()).isEqualByComparingTo("15.00");
            assertThat(resumen.itemsBotados().get(0).motivo()).isEqualTo(Motivo.SE_MALOGRO);
        }

        @Test
        @DisplayName("sin pérdidas el total es 0, no null")
        void sinPerdidas() {
            ResumenCompras resumen = servicio.generar(duenio);

            assertThat(resumen.total()).isEqualByComparingTo("0.00");
            assertThat(resumen.itemsBotados()).isEmpty();
        }

        @Test
        @DisplayName("un lote vencido hace 3 días entra; uno de hace 10, no")
        void ventanaDeSieteDias() {
            // cerradosEntre recibe el rango: se comprueba que el servicio pida
            // desde el inicio del día de hace 6 días.
            servicio.generar(duenio);

            org.mockito.ArgumentCaptor<LocalDateTime> desde =
                    org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
            org.mockito.Mockito.verify(loteRepository, org.mockito.Mockito.atLeastOnce())
                    .cerradosEntre(anyLong(), desde.capture(), any());

            assertThat(desde.getAllValues())
                    .as("la ventana actual empieza hace 6 días a las 00:00")
                    .contains(HOY.minusDays(6).atStartOfDay());
        }
    }

    @Nested
    @DisplayName("D27: el encargado ve qué se botó, pero no cuánto costó")
    class Roles {

        @Test
        @DisplayName("al encargado los montos le llegan en null")
        void encargadoSinMontos() {
            Lote vencido = loteVencidoHaceDias(3, "2");
            when(loteRepository.cerradosEntre(anyLong(), any(), any())).thenReturn(List.of(vencido));

            ResumenCompras resumen = servicio.generar(encargado);

            assertThat(resumen.total()).isNull();
            assertThat(resumen.totalSemanaAnterior()).isNull();
            assertThat(resumen.itemsBotados())
                    .as("qué se botó sí lo ve: es lo que más le sirve")
                    .hasSize(1);
        }

        @Test
        @DisplayName("al dueño le llegan con valor")
        void duenioConMontos() {
            Lote vencido = loteVencidoHaceDias(3, "2");
            when(loteRepository.cerradosEntre(anyLong(), any(), any())).thenReturn(List.of(vencido));

            ResumenCompras resumen = servicio.generar(duenio);

            assertThat(resumen.total()).isNotNull().isEqualByComparingTo("30.00");
            assertThat(resumen.totalSemanaAnterior()).isNotNull();
        }
    }

    @Test
    @DisplayName("sin historia de usos, la cobertura dice que está aprendiendo")
    void coberturaSinDatos() {
        ResumenCompras resumen = servicio.generar(duenio);

        assertThat(resumen.cobertura()).hasSize(1);
        assertThat(resumen.cobertura().get(0).consumo().hayDatos()).isFalse();
        assertThat(resumen.cobertura().get(0).consumo().etiqueta())
                .isEqualTo("Aún estamos aprendiendo cuánto usas");
    }

    @Test
    @DisplayName("con historia suficiente, la cobertura sale en días")
    void coberturaConDatos() {
        Lote lote = TestDatos.lote(crema, 2L, "10", HOY.plusDays(20));
        when(movimientoRepository.findByEmpresaIdAndTipoAndRevertidoFalseAndFechaBetween(
                anyLong(), eq(TipoMovimiento.USO), any(), any()))
                .thenReturn(List.of(
                        TestDatos.movimiento(crema, lote, TipoMovimiento.USO, "7", "105.00",
                                HOY.minusDays(5).atTime(12, 0)),
                        TestDatos.movimiento(crema, lote, TipoMovimiento.USO, "7", "105.00",
                                HOY.minusDays(1).atTime(12, 0))));
        when(movimientoRepository.primerMovimientoPorInsumo(anyLong()))
                .thenReturn(List.<Object[]>of(new Object[]{crema.getId(), HOY.minusDays(6).atTime(8, 0)}));

        ResumenCompras resumen = servicio.generar(duenio);

        // 14 baldes en 7 días observados = 2/día; con 3 de stock, 1 día.
        assertThat(resumen.cobertura().get(0).consumo().hayDatos()).isTrue();
        assertThat(resumen.cobertura().get(0).consumo().diasCobertura()).isEqualTo(1);
    }
}
