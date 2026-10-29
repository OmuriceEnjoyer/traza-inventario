package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.Empresa;
import com.traza.backend.entity.Insumo;
import com.traza.backend.entity.Unidad;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.InsumoRepository;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * Las dos columnas de la pantalla de 3 toques: los insumos que se ofrecen y las
 * cantidades de cada uno.
 */
@ExtendWith(MockitoExtension.class)
class InsumoServiceTest {

    @Mock private InsumoRepository insumoRepository;
    @Mock private LoteRepository loteRepository;
    @Mock private MovimientoRepository movimientoRepository;
    @Mock private EmpresaRepository empresaRepository;
    @Mock private HistorialService historialService;
    @Mock private AlertaService alertaService;
    @Mock private ApplicationEventPublisher eventPublisher;

    private InsumoService servicio;
    private Empresa empresa;
    private Insumo salsa;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        salsa = TestDatos.insumo(empresa, 1L, "Salsa de ají", Unidad.BALDE, "2", "30.00");
        servicio = new InsumoService(insumoRepository, loteRepository, movimientoRepository,
                empresaRepository, historialService, alertaService, eventPublisher,
                TestDatos.reloj());

        when(insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(anyLong()))
                .thenReturn(List.of(salsa));
        when(movimientoRepository.masUsadosDesde(anyLong(), any(LocalDateTime.class)))
                .thenReturn(List.of());
    }

    /** Una fila de las que devuelven las consultas de cantidades: cantidad y veces. */
    private static Object[] fila(String cantidad, long veces) {
        return new Object[]{new BigDecimal(cantidad), veces};
    }

    @Test
    @DisplayName("lo que se usa no es lo que se compra: cada columna trae sus propias cantidades")
    void usoYCompraTraenCantidadesDistintas() {
        when(movimientoRepository.cantidadesDeCompraFrecuentes(1L))
                .thenReturn(List.<Object[]>of(fila("5", 4), fila("3", 2)));
        when(movimientoRepository.cantidadesDeUsoFrecuentes(1L))
                .thenReturn(List.<Object[]>of(fila("1", 20)));

        InsumoService.Frecuente frecuente = servicio.frecuentes(empresa.getId(), 8).getFirst();

        assertThat(frecuente.cantidadesFrecuentes())
                .as("se compra de cinco en cinco")
                .containsExactly(new BigDecimal("5"), new BigDecimal("3"));
        assertThat(frecuente.cantidadesUsoFrecuentes())
                .as("y se usa de uno en uno")
                .containsExactly(BigDecimal.ONE);
    }

    @Test
    @DisplayName("un insumo recien creado ofrece 1, 2 y 5: la columna no puede salir vacia (D32)")
    void sinHistoriaOfreceElRellenoPorDefecto() {
        when(movimientoRepository.cantidadesDeCompraFrecuentes(1L)).thenReturn(List.of());
        when(movimientoRepository.cantidadesDeUsoFrecuentes(1L)).thenReturn(List.of());

        InsumoService.Frecuente frecuente = servicio.frecuentes(empresa.getId(), 8).getFirst();

        assertThat(frecuente.cantidadesFrecuentes())
                .as("sin botones, el unico camino seria teclear")
                .containsExactly(BigDecimal.ONE, BigDecimal.TWO, BigDecimal.valueOf(5));
        assertThat(frecuente.cantidadesUsoFrecuentes())
                .containsExactly(BigDecimal.ONE, BigDecimal.TWO, BigDecimal.valueOf(5));
    }

    @Test
    @DisplayName("el relleno va con la unidad: gramos de 50 en 50, no de 1 en 1 (D38)")
    void elRellenoDependeDeLaUnidad() {
        Insumo culantro = TestDatos.insumo(empresa, 2L, "Culantro", Unidad.GRAMO, "200", "0.02");
        when(insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(anyLong()))
                .thenReturn(List.of(culantro));
        when(movimientoRepository.cantidadesDeCompraFrecuentes(2L)).thenReturn(List.of());
        when(movimientoRepository.cantidadesDeUsoFrecuentes(2L)).thenReturn(List.of());

        InsumoService.Frecuente frecuente = servicio.frecuentes(empresa.getId(), 8).getFirst();

        assertThat(frecuente.cantidadesFrecuentes())
                .as("nadie compra 1 gramo de culantro")
                .containsExactly(BigDecimal.valueOf(50), BigDecimal.valueOf(100),
                        BigDecimal.valueOf(250));
    }

    @Test
    @DisplayName("las unidades sueltas se cuentan por docenas: 6, 12 y 24 (D38)")
    void lasUnidadesVanDeSeisEnSeis() {
        Insumo huevo = TestDatos.insumo(empresa, 3L, "Huevo", Unidad.UNIDAD, "30", "0.50");
        when(insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(anyLong()))
                .thenReturn(List.of(huevo));
        when(movimientoRepository.cantidadesDeCompraFrecuentes(3L)).thenReturn(List.of());
        when(movimientoRepository.cantidadesDeUsoFrecuentes(3L)).thenReturn(List.of());

        InsumoService.Frecuente frecuente = servicio.frecuentes(empresa.getId(), 8).getFirst();

        assertThat(frecuente.cantidadesFrecuentes())
                .containsExactly(BigDecimal.valueOf(6), BigDecimal.valueOf(12),
                        BigDecimal.valueOf(24));
    }

    @Test
    @DisplayName("nunca se ofrecen mas de 3 cantidades por columna")
    void comoMuchoTresCantidades() {
        when(movimientoRepository.cantidadesDeCompraFrecuentes(1L))
                .thenReturn(List.<Object[]>of(fila("5", 9), fila("3", 7), fila("2", 5), fila("1", 3)));
        when(movimientoRepository.cantidadesDeUsoFrecuentes(1L)).thenReturn(List.of());

        InsumoService.Frecuente frecuente = servicio.frecuentes(empresa.getId(), 8).getFirst();

        assertThat(frecuente.cantidadesFrecuentes()).hasSize(3);
    }
}
