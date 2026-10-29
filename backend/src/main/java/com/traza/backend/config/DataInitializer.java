package com.traza.backend.config;

import com.traza.backend.entity.*;
import com.traza.backend.repository.*;
import com.traza.backend.service.LoteService;
import com.traza.backend.service.MovimientoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * El restaurante de ejemplo, con los insumos y los números del prototipo.
 *
 * <p>Solo se activa con el perfil {@code demo}, nunca en producción.
 *
 * <p>Todas las fechas son <strong>relativas al día en que se ejecuta</strong>,
 * nunca fijas: si no, la ventana rodante de 7 días dejaría fuera los datos y
 * el día de la feria la sección Compras saldría vacía (Riesgo 8 del plan).
 *
 * <p>Deja esta foto: 3 insumos con algo que vence esta semana (uno mañana),
 * 2 por comprar —Pollo y Aceite, como en el prototipo— y el resto bien.
 */
@Configuration
@Profile("demo")
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private static final String USUARIO_DEMO = "demo";

    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionAlertaEmpresaRepository configuracionRepository;
    private final InsumoRepository insumoRepository;
    private final MovimientoRepository movimientoRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoteService loteService;
    private final MovimientoService movimientoService;
    private final Clock clock;

    /**
     * Sin valor por defecto a proposito: una clave escrita en el codigo acaba
     * en el repositorio y en produccion. Si falta, no se crea el usuario.
     */
    @Value("${demo.password:}")
    private String clavePlana;

    @Bean
    public ApplicationRunner cargarDatosDemo() {
        return args -> cargar();
    }

    @Transactional
    protected void cargar() {
        if (usuarioRepository.existsByUsername(USUARIO_DEMO)) {
            log.info("Los datos de demo ya estaban cargados, no se toca nada");
            return;
        }
        if (clavePlana == null || clavePlana.isBlank()) {
            log.warn("No hay DEMO_PASSWORD: no se cargan los datos de demo. "
                    + "Define la variable en backend/.env para usar el perfil demo.");
            return;
        }

        LocalDate hoy = LocalDate.now(clock);

        Empresa empresa = empresaRepository.save(Empresa.builder()
                .nombre("Pollería El Buen Sabor")
                .email("demo@elbuensabor.pe")
                .build());
        configuracionRepository.save(ConfiguracionAlertaEmpresa.porDefecto(empresa));

        Usuario duenio = usuarioRepository.save(Usuario.builder()
                .username(USUARIO_DEMO)
                .email("demo@elbuensabor.pe")
                .passwordHash(passwordEncoder.encode(clavePlana))
                .firstName("Rosa").lastName("Huamán")
                .role(Role.DUENO).enabled(true).empresa(empresa)
                .build());

        // Los 6 insumos del prototipo.
        Insumo salsa = crear(empresa, "Salsa de ají", Unidad.BALDE, "2", "28.00");
        Insumo mayonesa = crear(empresa, "Mayonesa", Unidad.BALDE, "2", "32.00");
        Insumo crema = crear(empresa, "Crema de ají", Unidad.BALDE, "2", "30.00");
        Insumo pollo = crear(empresa, "Pollo", Unidad.KG, "20", "11.50");
        Insumo aceite = crear(empresa, "Aceite", Unidad.BIDON, "3", "95.00");
        Insumo papa = crear(empresa, "Papa", Unidad.SACO, "4", "65.00");

        // --- Primero, lo que ya se gastó: da historia a "Cuánto te dura" (D23).
        // Estos lotes se consumen enteros, así que no dejan stock detrás.
        loteService.registrarCompra(pollo, bd("33"), hoy.plusDays(40), bd("379.50"), hoy.minusDays(22), duenio);
        loteService.registrarCompra(papa, bd("5.5"), hoy.plusDays(40), bd("357.50"), hoy.minusDays(22), duenio);

        // Once usos repartidos en tres semanas: pasa de sobra los umbrales de
        // D23 (7 días y 2 usos) sin llegar a ser una simulación completa, que
        // es trabajo de la F5.
        for (int diasAtras = 21; diasAtras >= 1; diasAtras -= 2) {
            usarEnElPasado(pollo, "3", duenio, hoy.minusDays(diasAtras));
            usarEnElPasado(papa, "0.5", duenio, hoy.minusDays(diasAtras));
        }

        // --- Ahora la foto de hoy ---

        // Lo que vence: uno mañana y dos dentro de la semana.
        loteService.registrarCompra(salsa, bd("5"), hoy.plusDays(1), bd("140.00"), hoy.minusDays(20), duenio);
        loteService.registrarCompra(crema, bd("3"), hoy.plusDays(4), bd("90.00"), hoy.minusDays(10), duenio);
        loteService.registrarCompra(mayonesa, bd("3"), hoy.plusDays(6), bd("96.00"), hoy.minusDays(8), duenio);

        // Los 2 que quedan bajo el mínimo: Pollo (rojo, 8 de 20) y Aceite
        // (ámbar, 2 de 3). Al Pollo se le pone vencimiento lejano para que no
        // cuente además como "vence esta semana".
        loteService.registrarCompra(pollo, bd("8"), hoy.plusDays(15), bd("92.00"), hoy.minusDays(2), duenio);
        loteService.registrarCompra(aceite, bd("2"), null, bd("190.00"), hoy.minusDays(15), duenio);

        // El resto, bien.
        loteService.registrarCompra(papa, bd("6"), hoy.plusDays(25), bd("390.00"), hoy.minusDays(5), duenio);

        // --- Pérdidas para "Lo que se botó" y "Qué compras de más" (D24, D25).
        // La crema de ají es el insumo que se bota una y otra vez, pero la
        // mayor parte sí se usa: si se perdiera todo lo comprado, la frase
        // diría "se botaron 7 de 7 baldes" y nadie se lo creería.
        Lote cremaVencida = loteService.registrarCompra(
                crema, bd("4"), hoy.minusDays(2), bd("120.00"), hoy.minusDays(18), duenio);
        usarLoteEnElPasado(cremaVencida, "2", duenio, hoy.minusDays(12));
        mermarEnElPasado(cremaVencida, "1", duenio, hoy.minusDays(3));

        // Y algo en la semana anterior, para que la comparación no salga en 0.
        Lote cremaSemanaPasada = loteService.registrarCompra(
                crema, bd("3"), hoy.plusDays(30), bd("90.00"), hoy.minusDays(25), duenio);
        usarLoteEnElPasado(cremaSemanaPasada, "2", duenio, hoy.minusDays(20));
        mermarEnElPasado(cremaSemanaPasada, "1", duenio, hoy.minusDays(9));

        // Cierra lo que ya pasó de fecha: congela su pérdida y mueve las alertas.
        loteService.cerrarVencidos(hoy);

        log.info("Datos de demo cargados. Restaurante '{}', usuario '{}' "
                        + "(la clave es la de DEMO_PASSWORD)",
                empresa.getNombre(), USUARIO_DEMO);
    }

    private Insumo crear(Empresa empresa, String nombre, Unidad unidad,
                         String minimo, String costoReferencia) {
        Insumo insumo = insumoRepository.save(Insumo.builder()
                .codigo(empresa.siguienteCodigoInsumo())
                .nombre(nombre)
                .unidad(unidad)
                .minimo(bd(minimo))
                .costoUnitarioReferencia(bd(costoReferencia))
                .activo(true)
                .empresa(empresa)
                .build());
        empresaRepository.save(empresa);
        return insumo;
    }

    /**
     * Registra el uso por el servicio —para que el stock y los lotes queden
     * bien— y después le corrige la fecha. Los servicios toman la hora del
     * {@code Clock} y no aceptan fechas pasadas: es lo correcto en producción,
     * pero la demo necesita historia.
     */
    private void usarEnElPasado(Insumo insumo, String cantidad, Usuario usuario, LocalDate dia) {
        List<Movimiento> movimientos = movimientoService.registrarUso(insumo, bd(cantidad), usuario);
        movimientos.forEach(m -> m.setFecha(dia.atTime(12, 0)));
        movimientoRepository.saveAll(movimientos);
    }

    /** Uso de un lote concreto: con FEFO no se puede elegir cuál se gasta. */
    private void usarLoteEnElPasado(Lote lote, String cantidad, Usuario usuario, LocalDate dia) {
        Movimiento uso = movimientoService.registrarUsoDeLote(lote, bd(cantidad), usuario);
        if (uso != null) {
            uso.setFecha(dia.atTime(12, 0));
            movimientoRepository.save(uso);
        }
    }

    private void mermarEnElPasado(Lote lote, String cantidad, Usuario usuario, LocalDate dia) {
        Movimiento merma = movimientoService.registrarMerma(lote, bd(cantidad), "se malogró", usuario);
        if (merma != null) {
            merma.setFecha(dia.atTime(12, 0));
            movimientoRepository.save(merma);
        }
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }
}
