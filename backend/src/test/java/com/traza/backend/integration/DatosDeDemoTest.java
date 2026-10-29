package com.traza.backend.integration;

import com.traza.backend.entity.*;
import com.traza.backend.repository.*;
import com.traza.backend.service.DemoDataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Recorre los datos que genera la demo y comprueba que son <strong>coherentes
 * en el tiempo</strong>: ningún uso antes de la compra de su lote, ninguna
 * alerta antes de que su lote existiera, ningún vencimiento anterior a su
 * registro.
 *
 * <p>Sin esto, un error en el generador solo se ve el día de la feria, cuando
 * alguien mira una fila y pregunta cómo se usó algo que todavía no se había
 * comprado.
 */
@ActiveProfiles("demo")
@TestPropertySource(properties = {
        "demo.password=DemoDePrueba1",
        "demo.password.encargado=EncargadoDePrueba1"
})
class DatosDeDemoTest extends AbstractPostgresContainerTest {

    @Autowired private DemoDataService demoDataService;
    @Autowired private EmpresaRepository empresaRepository;
    @Autowired private InsumoRepository insumoRepository;
    @Autowired private LoteRepository loteRepository;
    @Autowired private MovimientoRepository movimientoRepository;
    @Autowired private AlertaRepository alertaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracionAlertaEmpresaRepository configuracionRepository;
    @Autowired private Clock clock;

    private Empresa empresa;
    private LocalDate hoy;

    /**
     * Generar la demo entera cuesta unos segundos, así que se hace una vez por
     * clase y no en cada prueba: todas las de aquí solo leen.
     */
    private static boolean generada = false;

    @BeforeEach
    void setUp() {
        if (!generada) {
            // El ApplicationRunner ya la cargó al arrancar el contexto;
            // reiniciar deja la misma foto y, de paso, prueba el borrado.
            demoDataService.reiniciar();
            generada = true;
        }
        empresa = empresaRepository.findAll().stream()
                .filter(e -> e.getNombre().startsWith("Pollería"))
                .findFirst()
                .orElseThrow();
        hoy = LocalDate.now(clock);
    }

    @Test
    @DisplayName("ningun uso ni merma es anterior a la compra de su lote")
    void ningunMovimientoAntesDeSuLote() {
        Map<Long, Lote> lotes = loteRepository.findAll().stream()
                .collect(Collectors.toMap(Lote::getId, Function.identity()));

        List<Movimiento> movimientos = movimientoRepository
                .findByEmpresaIdOrderByFechaDesc(empresa.getId());

        assertThat(movimientos).isNotEmpty();
        for (Movimiento m : movimientos) {
            if (m.getLote() == null) {
                continue;
            }
            Lote lote = lotes.get(m.getLote().getId());
            assertThat(m.getFecha().toLocalDate())
                    .as("%s de %s (lote %s, comprado el %s)", m.getTipo(),
                            m.getInsumo().getNombre(), lote.getCodigo(), lote.getFechaRegistro())
                    .isAfterOrEqualTo(lote.getFechaRegistro());
            assertThat(m.getFecha().toLocalDate())
                    .as("nada pasa en el futuro")
                    .isBeforeOrEqualTo(hoy);
        }
    }

    @Test
    @DisplayName("ningun lote vence antes de haberse comprado, y la historia cabe en 4 semanas")
    void lasFechasDeLosLotesSonCoherentes() {
        List<Lote> lotes = loteRepository.findAll();

        assertThat(lotes).isNotEmpty();
        for (Lote lote : lotes) {
            assertThat(lote.getFechaRegistro())
                    .as("lote %s", lote.getCodigo())
                    .isBetween(hoy.minusDays(40), hoy);
            if (lote.getFechaVencimiento() != null) {
                assertThat(lote.getFechaVencimiento())
                        .as("lote %s vence antes de comprarse", lote.getCodigo())
                        .isAfterOrEqualTo(lote.getFechaRegistro());
            }
        }
    }

    @Test
    @DisplayName("cada alerta nace cuando su lote entro en la ventana de aviso, nunca antes")
    void lasAlertasNacenCuandoTocaba() {
        int diasAviso = configuracionRepository.findByEmpresaId(empresa.getId())
                .orElseThrow().getDiasAvisoVencimiento();

        List<Alerta> alertas = alertaRepository.findByEmpresaIdOrderByCreatedAtDesc(empresa.getId());

        assertThat(alertas).isNotEmpty();
        for (Alerta alerta : alertas) {
            Lote lote = alerta.getLote();
            assertThat(alerta.getCreatedAt().toLocalDate())
                    .as("alerta %s", alerta.getMensaje())
                    .isBeforeOrEqualTo(hoy);
            if (lote == null || lote.getFechaVencimiento() == null) {
                continue;
            }
            assertThat(alerta.getCreatedAt().toLocalDate())
                    .as("la alerta del lote %s nacio antes que el lote", lote.getCodigo())
                    .isAfterOrEqualTo(lote.getFechaRegistro());

            if (alerta.getTipo() == TipoAlerta.VENCE_PRONTO) {
                LocalDate entroEnLaVentana = lote.getFechaVencimiento().minusDays(diasAviso);
                LocalDate esperada = entroEnLaVentana.isBefore(lote.getFechaRegistro())
                        ? lote.getFechaRegistro()
                        : entroEnLaVentana;
                assertThat(alerta.getCreatedAt().toLocalDate())
                        .as("lote %s vence el %s", lote.getCodigo(), lote.getFechaVencimiento())
                        .isEqualTo(esperada);
            }
        }
    }

    @Test
    @DisplayName("la foto de hoy es la que se va a enseñar en la feria")
    void laFotoDeHoyEsLaQueSeEnsena() {
        List<Insumo> insumos = insumoRepository
                .findByEmpresaIdAndActivoTrueOrderByNombreAsc(empresa.getId());

        assertThat(insumos).as("un restaurante de verdad, no seis insumos").hasSizeGreaterThanOrEqualTo(15);

        Map<Long, BigDecimal> stock = loteRepository.findAll().stream()
                .filter(l -> l.getEstado() == EstadoLote.VIGENTE)
                .collect(Collectors.groupingBy(l -> l.getInsumo().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Lote::getCantidadRestante, BigDecimal::add)));

        long bajoElMinimo = insumos.stream()
                .filter(i -> stock.getOrDefault(i.getId(), BigDecimal.ZERO)
                        .compareTo(i.getMinimo()) < 0)
                .count();
        assertThat(bajoElMinimo)
                .as("tiene que haber algo que comprar, pero no todo")
                .isBetween(1L, (long) insumos.size() / 2);

        long vencenEstaSemana = loteRepository.findAll().stream()
                .filter(l -> l.getEstado() == EstadoLote.VIGENTE)
                .filter(l -> l.getFechaVencimiento() != null)
                .filter(l -> !l.getFechaVencimiento().isAfter(hoy.plusDays(7)))
                .count();
        assertThat(vencenEstaSemana).as("Inicio no puede salir vacío").isPositive();
    }

    @Test
    @DisplayName("los dos usuarios de la feria existen y estan en la misma empresa")
    void losDosUsuariosExisten() {
        Usuario duenio = usuarioRepository.findByUsername(DemoDataService.USUARIO_DUENIO)
                .orElseThrow();
        Usuario encargado = usuarioRepository.findByUsername(DemoDataService.USUARIO_ENCARGADO)
                .orElseThrow();

        assertThat(duenio.getRole()).isEqualTo(Role.DUENO);
        assertThat(encargado.getRole()).isEqualTo(Role.ENCARGADO);
        assertThat(encargado.getEmpresa().getId()).isEqualTo(duenio.getEmpresa().getId());
    }

    /**
     * En Railway el servicio se duerme y vuelve a arrancar (D37), así que el
     * cargador se ejecuta muchas veces al día. Si no fuera idempotente, cada
     * despertar duplicaría el restaurante o lo regeneraría a mitad de una
     * demostración.
     */
    @Test
    @DisplayName("arrancar otra vez no duplica ni regenera la demo")
    void arrancarDosVecesNoTocaNada() {
        Long empresaId = empresa.getId();
        long insumos = insumoRepository.count();
        long lotes = loteRepository.count();
        long movimientos = movimientoRepository.count();
        long alertas = alertaRepository.count();
        long usuarios = usuarioRepository.count();

        assertThat(demoDataService.cargarSiHaceFalta())
                .as("ya estaba cargada: no genera nada y lo dice devolviendo null")
                .isNull();
        assertThat(demoDataService.cargarSiHaceFalta()).isNull();

        assertThat(empresaRepository.findAll())
                .as("una sola empresa de demo, y la misma de antes")
                .filteredOn(e -> e.getId().equals(empresaId))
                .hasSize(1);
        assertThat(insumoRepository.count()).isEqualTo(insumos);
        assertThat(loteRepository.count()).isEqualTo(lotes);
        assertThat(movimientoRepository.count()).isEqualTo(movimientos);
        assertThat(alertaRepository.count()).isEqualTo(alertas);
        assertThat(usuarioRepository.count()).isEqualTo(usuarios);
    }

    @Test
    @DisplayName("reiniciar deja la misma foto: la demo se puede ensayar")
    void reiniciarEsRepetible() {
        DemoDataService.Resumen primera = demoDataService.reiniciar();
        DemoDataService.Resumen segunda = demoDataService.reiniciar();

        assertThat(segunda)
                .as("con la semilla fija, dos reinicios dan los mismos numeros")
                .isEqualTo(primera);
    }
}
