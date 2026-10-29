package com.traza.backend.service;

import com.traza.backend.TestDatos;
import com.traza.backend.entity.*;
import com.traza.backend.exception.InsufficientStockException;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.traza.backend.TestDatos.HOY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MovimientoServiceTest {

    @Mock private MovimientoRepository movimientoRepository;
    @Mock private LoteRepository loteRepository;
    @Mock private AlertaService alertaService;
    @Mock private HistorialService historialService;
    @Mock private com.traza.backend.repository.CambioRegistroRepository cambioRepository;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    private MovimientoService servicio;
    private Empresa empresa;
    private Insumo pollo;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        empresa = TestDatos.empresa();
        pollo = TestDatos.insumo(empresa);
        usuario = TestDatos.duenio(empresa);
        servicio = new MovimientoService(movimientoRepository, loteRepository,
                alertaService, historialService, eventPublisher, TestDatos.reloj());
        // El historial se graba con un constructor encadenado; en estas pruebas
        // solo importa que no reviente.
        // La edicion se arma encadenando metodos de una clase interna, asi que
        // es mas simple darle un HistorialService de verdad con el repositorio
        // mockeado que intentar mockear la cadena.
        when(historialService.edicionDe(any(), any(), any(), any(), any()))
                .thenReturn(new HistorialService(cambioRepository, TestDatos.reloj())
                        .edicionDe(TipoEntidad.LOTE, 1L, "L0001", empresa, usuario));
        when(movimientoRepository.save(any(Movimiento.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(loteRepository.save(any(Lote.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private List<Movimiento> movimientosGrabados() {
        ArgumentCaptor<Movimiento> captor = ArgumentCaptor.forClass(Movimiento.class);
        verify(movimientoRepository, atLeast(0)).save(captor.capture());
        return captor.getAllValues();
    }

    @Nested
    @DisplayName("FEFO: se consume primero lo que vence primero")
    class Fefo {

        @Test
        @DisplayName("una cantidad que no cabe en un lote se reparte entre varios")
        void repartoEnVariosLotes() {
            Lote primero = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));
            Lote segundo = TestDatos.lote(pollo, 2L, "10", HOY.plusDays(5));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(primero, segundo));

            List<Movimiento> movimientos = servicio.registrarUso(pollo, new BigDecimal("8"), usuario);

            assertThat(movimientos).hasSize(2);
            assertThat(movimientos.get(0).getCantidad()).isEqualByComparingTo("5");
            assertThat(movimientos.get(1).getCantidad()).isEqualByComparingTo("3");
            assertThat(primero.getCantidadRestante()).isEqualByComparingTo("0");
            assertThat(segundo.getCantidadRestante()).isEqualByComparingTo("7");
        }

        @Test
        @DisplayName("el lote que llega a 0 queda agotado; el siguiente sigue vigente")
        void loteQueSeAgota() {
            Lote primero = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));
            Lote segundo = TestDatos.lote(pollo, 2L, "10", HOY.plusDays(5));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(primero, segundo));

            servicio.registrarUso(pollo, new BigDecimal("8"), usuario);

            assertThat(primero.getEstado()).isEqualTo(EstadoLote.AGOTADO);
            assertThat(primero.getFechaCierre()).isNotNull();
            assertThat(segundo.getEstado()).isEqualTo(EstadoLote.VIGENTE);
        }

        @Test
        @DisplayName("un lote que cubre justo la cantidad genera un solo movimiento")
        void loteExacto() {
            Lote unico = TestDatos.lote(pollo, 1L, "8", HOY.plusDays(3));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(unico));

            List<Movimiento> movimientos = servicio.registrarUso(pollo, new BigDecimal("8"), usuario);

            assertThat(movimientos).hasSize(1);
            assertThat(unico.getCantidadRestante()).isEqualByComparingTo("0");
            assertThat(unico.getEstado()).isEqualTo(EstadoLote.AGOTADO);
        }

        @Test
        @DisplayName("si no alcanza, el mensaje dice cuánto queda de verdad")
        void cantidadInsuficiente() {
            Lote unico = TestDatos.lote(pollo, 1L, "8", HOY.plusDays(3));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(unico));

            assertThatThrownBy(() -> servicio.registrarUso(pollo, new BigDecimal("20"), usuario))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessage("Solo quedan 8 kg de Pollo");

            assertThat(unico.getCantidadRestante())
                    .as("un uso que falla no toca nada")
                    .isEqualByComparingTo("8");
            verify(movimientoRepository, never()).save(any());
        }

        @Test
        @DisplayName("el valorizado se congela con el costo del lote, no con el del insumo")
        void valorizadoPorLote() {
            // 10 kg que costaron S/ 150 => S/ 15 el kg, no los S/ 10 de referencia.
            Lote caro = TestDatos.lote(pollo, 1L, "10", HOY.plusDays(2), "150.00");
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(caro));

            List<Movimiento> movimientos = servicio.registrarUso(pollo, new BigDecimal("4"), usuario);

            assertThat(movimientos.get(0).getValorizado()).isEqualByComparingTo("60.00");
        }

        @Test
        @DisplayName("sin costo de compra se valoriza con el costo de referencia del insumo (D16)")
        void valorizadoConCostoDeReferencia() {
            Lote sinCosto = TestDatos.lote(pollo, 1L, "10", HOY.plusDays(2));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(sinCosto));

            List<Movimiento> movimientos = servicio.registrarUso(pollo, new BigDecimal("4"), usuario);

            assertThat(movimientos.get(0).getValorizado()).isEqualByComparingTo("40.00");
        }
    }

    @Nested
    @DisplayName("Merma: siempre sobre un lote concreto")
    class Merma {

        @Test
        @DisplayName("mermar el lote entero lo deja MERMADO y en 0")
        void mermaTotal() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));

            Movimiento movimiento = servicio.registrarMerma(lote, null, "se malogró", usuario);

            assertThat(movimiento.getTipo()).isEqualTo(TipoMovimiento.MERMA);
            assertThat(movimiento.getCantidad()).isEqualByComparingTo("5");
            assertThat(movimiento.getValorizado()).isEqualByComparingTo("50.00");
            assertThat(lote.getCantidadRestante()).isEqualByComparingTo("0");
            assertThat(lote.getEstado()).isEqualTo(EstadoLote.MERMADO);
        }

        @Test
        @DisplayName("una merma parcial deja el lote vigente con el resto")
        void mermaParcial() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(4));

            Movimiento movimiento = servicio.registrarMerma(lote, new BigDecimal("1"), "golpeado", usuario);

            assertThat(movimiento.getCantidad()).isEqualByComparingTo("1");
            assertThat(lote.getCantidadRestante()).isEqualByComparingTo("4");
            assertThat(lote.getEstado()).isEqualTo(EstadoLote.VIGENTE);
        }

        @Test
        @DisplayName("mermar un lote ya vencido no graba movimiento: esa pérdida ya se contó (D17, D30)")
        void mermaSobreLoteYaVencido() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.minusDays(1));
            lote.cerrar(EstadoLote.VENCIDO, HOY.atStartOfDay());
            BigDecimal perdidaAlVencer = lote.getValorPerdido();

            Movimiento movimiento = servicio.registrarMerma(lote, null, "se malogró", usuario);

            assertThat(movimiento).as("no hay movimiento que grabar").isNull();
            verify(movimientoRepository, never()).save(any());
            assertThat(lote.getValorPerdido())
                    .as("la pérdida congelada al vencer no se toca")
                    .isEqualByComparingTo(perdidaAlVencer);
        }

        @Test
        @DisplayName("merma parcial y después agotar el resto usándolo: la merma cuenta y el lote cierra sin pérdida")
        void mermaParcialYLuegoSeUsaElResto() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(6));

            Movimiento merma = servicio.registrarMerma(lote, new BigDecimal("1"), "golpeado", usuario);
            servicio.registrarUsoDeLote(lote, new BigDecimal("4"), usuario);

            assertThat(merma.getValorizado())
                    .as("la merma parcial sigue contando como pérdida")
                    .isEqualByComparingTo("10.00");
            assertThat(lote.getEstado()).isEqualTo(EstadoLote.AGOTADO);
            assertThat(lote.getValorPerdido())
                    .as("no sobró nada al cerrar: la única pérdida fue la merma")
                    .isEqualByComparingTo("0.00");
        }
    }

    @Nested
    @DisplayName("D15: un lote avisado que llega a 0 cierra su alerta en la misma transacción")
    class CierreAutomaticoDeAlertas {

        @Test
        @DisplayName("por FEFO")
        void porFefo() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));
            when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any()))
                    .thenReturn(List.of(lote));

            servicio.registrarUso(pollo, new BigDecimal("5"), usuario);

            verify(alertaService).cerrarAlertasDeLote(
                    eq(lote), eq(EstadoAlerta.RESUELTA_USADA), eq(usuario), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("por uso de ese lote concreto")
        void porUsoDeLote() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));

            servicio.registrarUsoDeLote(lote, new BigDecimal("5"), usuario);

            verify(alertaService).cerrarAlertasDeLote(
                    eq(lote), eq(EstadoAlerta.RESUELTA_USADA), eq(usuario), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("por un ajuste de corrección que lo deja en 0")
        void porAjusteSalida() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));

            Movimiento ajuste = servicio.registrarAjuste(lote, new BigDecimal("5"), BigDecimal.ZERO,
                    usuario, HOY.atTime(10, 0));

            assertThat(ajuste.getTipo()).isEqualTo(TipoMovimiento.AJUSTE_SALIDA);
            assertThat(lote.getEstado()).isEqualTo(EstadoLote.AGOTADO);
            verify(alertaService).cerrarAlertasDeLote(
                    eq(lote), eq(EstadoAlerta.RESUELTA_USADA), eq(usuario), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("mermar el lote entero lo cierra como RESUELTA_MERMA, no como usada")
        void porMermaTotal() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));

            servicio.registrarMerma(lote, null, "se malogró", usuario);

            verify(alertaService).cerrarAlertasDeLote(
                    eq(lote), eq(EstadoAlerta.RESUELTA_MERMA), eq(usuario), any(LocalDateTime.class));
        }

        @Test
        @DisplayName("D14: el movimiento y el cierre de su alerta llevan la misma marca de tiempo")
        void mismaMarcaDeTiempo() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(1));

            Movimiento movimiento = servicio.registrarUsoDeLote(lote, new BigDecimal("5"), usuario);

            ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
            verify(alertaService).cerrarAlertasDeLote(any(), any(), any(), captor.capture());
            assertThat(captor.getValue()).isEqualTo(movimiento.getFecha());
        }
    }

    @Nested
    @DisplayName("Ajustes: el signo lo da el tipo, no la cantidad (D19)")
    class Ajustes {

        @Test
        @DisplayName("subir la cantidad deja un AJUSTE_ENTRADA positivo")
        void subirCantidad() {
            Lote lote = TestDatos.lote(pollo, 1L, "3", HOY.plusDays(10));

            Movimiento ajuste = servicio.registrarAjuste(lote, new BigDecimal("3"), new BigDecimal("5"),
                    usuario, HOY.atTime(10, 0));

            assertThat(ajuste.getTipo()).isEqualTo(TipoMovimiento.AJUSTE_ENTRADA);
            assertThat(ajuste.getCantidad()).isEqualByComparingTo("2");
            assertThat(lote.getCantidadRestante()).isEqualByComparingTo("5");
        }

        @Test
        @DisplayName("bajar la cantidad deja un AJUSTE_SALIDA, también positivo")
        void bajarCantidad() {
            Lote lote = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(10));

            Movimiento ajuste = servicio.registrarAjuste(lote, new BigDecimal("5"), new BigDecimal("3"),
                    usuario, HOY.atTime(10, 0));

            assertThat(ajuste.getTipo()).isEqualTo(TipoMovimiento.AJUSTE_SALIDA);
            assertThat(ajuste.getCantidad()).isEqualByComparingTo("2");
            assertThat(lote.getCantidadRestante()).isEqualByComparingTo("3");
        }
    }

    @Test
    @DisplayName("los lotes sin vencimiento los ordena el repositorio al final, no el servicio")
    void ordenFefoLoDaLaConsulta() {
        Lote queVence = TestDatos.lote(pollo, 1L, "5", HOY.plusDays(3));
        Lote noVence = TestDatos.lote(pollo, 2L, "5", null);
        // El orden es el que devuelve vigentesParaConsumo(): perecibles primero.
        when(loteRepository.vigentesParaConsumo(eq(pollo.getId()), any(LocalDate.class)))
                .thenReturn(List.of(queVence, noVence));

        List<Movimiento> movimientos = servicio.registrarUso(pollo, new BigDecimal("7"), usuario);

        assertThat(movimientos.get(0).getLote()).isEqualTo(queVence);
        assertThat(movimientos.get(1).getLote()).isEqualTo(noVence);
        assertThat(noVence.getCantidadRestante()).isEqualByComparingTo("3");
    }

    @Nested
    @DisplayName("Deshacer: se compensa, no se borra")
    class Deshacer {

        private Movimiento usoDe(Lote lote, String cantidad) {
            Movimiento uso = Movimiento.builder()
                    .id(500L)
                    .empresa(empresa)
                    .insumo(pollo)
                    .lote(lote)
                    .tipo(TipoMovimiento.USO)
                    .cantidad(new BigDecimal(cantidad))
                    .valorizado(new BigDecimal("10.00"))
                    .fecha(TestDatos.reloj().instant().atZone(TestDatos.reloj().getZone())
                            .toLocalDateTime())
                    .build();
            when(movimientoRepository.findByIdAndEmpresaId(500L, empresa.getId()))
                    .thenReturn(java.util.Optional.of(uso));
            return uso;
        }

        @Test
        @DisplayName("la cantidad vuelve al lote con un ajuste, y el original queda marcado")
        void devuelveLaCantidadYDejaRastro() {
            Lote lote = TestDatos.lote(pollo, 1L, "7", HOY.plusDays(3));
            Movimiento uso = usoDe(lote, "3");

            servicio.deshacer(List.of(500L), usuario, empresa.getId());

            assertThat(lote.getCantidadRestante())
                    .as("vuelven los 3 que se habian usado")
                    .isEqualByComparingTo("10");
            assertThat(uso.isRevertido()).isTrue();
            assertThat(movimientosGrabados())
                    .extracting(Movimiento::getTipo)
                    .as("el original se queda; al lado aparece el ajuste que lo compensa")
                    .contains(TipoMovimiento.AJUSTE_ENTRADA);
        }

        @Test
        @DisplayName("un lote que el uso habia agotado se reabre")
        void reabreElLoteAgotado() {
            Lote lote = TestDatos.lote(pollo, 1L, "0", HOY.plusDays(3));
            lote.cerrar(EstadoLote.AGOTADO, HOY.atTime(12, 0));
            Movimiento uso = usoDe(lote, "5");

            servicio.deshacer(List.of(500L), usuario, empresa.getId());

            assertThat(lote.getEstado()).isEqualTo(EstadoLote.VIGENTE);
            assertThat(lote.getCantidadRestante()).isEqualByComparingTo("5");
            verify(alertaService).reabrirLasResueltasPor(eq(uso), any());
        }

        @Test
        @DisplayName("no se deshace dos veces")
        void noSeDeshaceDosVeces() {
            Lote lote = TestDatos.lote(pollo, 1L, "7", HOY.plusDays(3));
            Movimiento uso = usoDe(lote, "3");
            uso.setRevertido(true);

            assertThatThrownBy(() -> servicio.deshacer(List.of(500L), usuario, empresa.getId()))
                    .isInstanceOf(com.traza.backend.exception.BadRequestException.class)
                    .hasMessageContaining("ya se deshizo");
        }

        @Test
        @DisplayName("pasada la ventana ya no se deshace: se corrige desde el insumo")
        void pasadaLaVentanaNoSeDeshace() {
            Lote lote = TestDatos.lote(pollo, 1L, "7", HOY.plusDays(3));
            Movimiento uso = usoDe(lote, "3");
            uso.setFecha(uso.getFecha().minusHours(2));

            assertThatThrownBy(() -> servicio.deshacer(List.of(500L), usuario, empresa.getId()))
                    .isInstanceOf(com.traza.backend.exception.BadRequestException.class)
                    .hasMessageContaining("tiempo");
        }

        @Test
        @DisplayName("una compra no se deshace por aqui")
        void unaCompraNoSeDeshace() {
            Lote lote = TestDatos.lote(pollo, 1L, "7", HOY.plusDays(3));
            Movimiento compra = usoDe(lote, "3");
            compra.setTipo(TipoMovimiento.COMPRA);

            assertThatThrownBy(() -> servicio.deshacer(List.of(500L), usuario, empresa.getId()))
                    .isInstanceOf(com.traza.backend.exception.BadRequestException.class);
        }
    }
}
