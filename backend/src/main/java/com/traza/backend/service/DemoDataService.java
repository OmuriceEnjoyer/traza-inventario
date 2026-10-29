package com.traza.backend.service;

import com.traza.backend.entity.*;
import com.traza.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * El restaurante de ejemplo: una pollería con 19 insumos y cuatro semanas de
 * historia, generada el día en que se ejecuta.
 *
 * <p>Solo existe con los perfiles {@code demo} y {@code dev}, nunca en
 * producción.
 *
 * <p>Todo es <strong>relativo a hoy</strong>: con fechas fijas, la ventana
 * rodante de 7 días de la sección Compras dejaría los datos fuera y el día de
 * la feria saldría vacía (Riesgo 8).
 *
 * <p>Y todo es <strong>repetible</strong>: la variación del consumo sale de un
 * {@link Random} con semilla fija, así que reiniciar la demo devuelve la misma
 * foto. Una demo que cambia sola no se puede ensayar.
 *
 * <p>Las fechas se generan en orden: un insumo se compra y después se usa, día
 * a día, así que ningún movimiento es anterior a la compra de su lote y ninguna
 * alerta nace antes que el lote al que apunta.
 */
@Service
@Profile({"demo", "dev"})
@RequiredArgsConstructor
@Slf4j
public class DemoDataService {

    public static final String USUARIO_DUENIO = "demo";
    public static final String USUARIO_ENCARGADO = "encargado";
    private static final String EMPRESA = "Pollería El Buen Sabor";

    /** Cuatro semanas: el mínimo para que "Cuánto te dura" (D23) tenga de dónde. */
    private static final int DIAS_HISTORIA = 28;

    /** Los últimos días sin reponer, para que algo quede bajo el mínimo. */
    private static final int DIAS_SIN_REPONER = 3;

    private static final long SEMILLA = 42L;

    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionAlertaEmpresaRepository configuracionRepository;
    private final InsumoRepository insumoRepository;
    private final LoteRepository loteRepository;
    private final MovimientoRepository movimientoRepository;
    private final AlertaRepository alertaRepository;
    private final CambioRegistroRepository cambioRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoteService loteService;
    private final MovimientoService movimientoService;
    private final AlertaService alertaService;
    private final Clock clock;

    /**
     * Sin valor por defecto a propósito: una clave escrita en el código acaba
     * en el repositorio y en producción. Si falta, no se carga nada.
     */
    @Value("${demo.password:}")
    private String claveDuenio;

    /** Si no se define, el encargado usa la misma clave que el dueño. */
    @Value("${demo.password.encargado:}")
    private String claveEncargado;

    /** Los vencimientos se aplican al final; ver {@link #comprar}. */
    private final List<Vencimiento> vencimientosPendientes = new ArrayList<>();

    /** Qué quedó cargado, para poder verlo sin entrar a la base. */
    public record Resumen(String empresa, int insumos, long lotes, long movimientos, long alertas) {
    }

    /** El papel que cada insumo juega en la foto de hoy. */
    private enum Papel {
        /** Se repone con normalidad: termina sobre su mínimo. */
        NORMAL,
        /** Su última compra vence mañana. */
        VENCE_MANANA,
        /** Su última compra vence dentro de la semana. */
        VENCE_SEMANA,
        /** Lleva unos días sin reponerse: termina bajo el mínimo. */
        BAJO_MINIMO,
        /** Compra más de lo que alcanza a usar: aparece en §4.3. */
        SOBRECOMPRA,
        /** Recién dado de alta: "Aún estamos aprendiendo cuánto usas". */
        SIN_HISTORIA
    }

    /**
     * @param consumoDiario lo que se usa un día normal
     * @param vidaUtil      días entre la compra y el vencimiento; null si no vence
     * @param compra        lo que se compra de una vez
     */
    private record Perfil(String nombre, Unidad unidad, String minimo, String costo,
                          String consumoDiario, Integer vidaUtil, String compra, Papel papel) {
    }

    private static final List<Perfil> CARTA = List.of(
            new Perfil("Pollo entero", Unidad.KG, "20", "11.50", "18", 4, "60", Papel.BAJO_MINIMO),
            new Perfil("Pechuga de pollo", Unidad.KG, "10", "16.00", "6", 4, "25", Papel.NORMAL),
            new Perfil("Papa blanca", Unidad.SACO, "4", "65.00", "1.2", 20, "8", Papel.NORMAL),
            new Perfil("Camote", Unidad.SACO, "2", "70.00", "0.4", 20, "4", Papel.NORMAL),
            new Perfil("Arroz", Unidad.SACO, "3", "180.00", "0.5", null, "6", Papel.NORMAL),
            new Perfil("Aceite vegetal", Unidad.BIDON, "3", "95.00", "0.6", null, "6", Papel.BAJO_MINIMO),
            new Perfil("Salsa de ají", Unidad.BALDE, "2", "28.00", "0.8", 10, "5", Papel.VENCE_MANANA),
            new Perfil("Crema de ají", Unidad.BALDE, "2", "30.00", "0.7", 10, "5", Papel.SOBRECOMPRA),
            new Perfil("Mayonesa", Unidad.BALDE, "2", "32.00", "0.6", 12, "4", Papel.VENCE_SEMANA),
            new Perfil("Mostaza", Unidad.BALDE, "1", "26.00", "0.2", 20, "3", Papel.NORMAL),
            new Perfil("Lechuga", Unidad.JABA, "2", "18.00", "1.5", 4, "8", Papel.SOBRECOMPRA),
            new Perfil("Tomate", Unidad.JABA, "2", "35.00", "1.2", 6, "7", Papel.VENCE_SEMANA),
            new Perfil("Limón", Unidad.JABA, "1", "40.00", "0.8", 8, "5", Papel.NORMAL),
            new Perfil("Culantro", Unidad.ATADO, "4", "1.50", "3", 4, "12", Papel.NORMAL),
            new Perfil("Cebolla roja", Unidad.SACO, "2", "55.00", "0.5", 20, "4", Papel.NORMAL),
            new Perfil("Ajo molido", Unidad.KG, "2", "14.00", "0.4", 30, "4", Papel.NORMAL),
            new Perfil("Carbón", Unidad.SACO, "5", "25.00", "1.5", null, "12", Papel.NORMAL),
            new Perfil("Sal", Unidad.SACO, "1", "22.00", "0.1", null, "2", Papel.SIN_HISTORIA),
            new Perfil("Vinagre", Unidad.BOTELLA, "4", "6.50", "0.3", null, "12", Papel.SIN_HISTORIA));

    // --- entrada ------------------------------------------------------------

    /**
     * El cerrojo del endpoint de reinicio: solo la empresa de ejemplo.
     *
     * <p>Recibe el id y no la entidad: {@code usuario.getEmpresa()} es un proxy
     * perezoso y el controlador corre fuera de transacción
     * ({@code open-in-view=false}), así que leerle el nombre allí revienta.
     */
    @Transactional(readOnly = true)
    public boolean esLaEmpresaDeDemo(Long empresaId) {
        return empresaRepository.findById(empresaId)
                .map(e -> EMPRESA.equals(e.getNombre()))
                .orElse(false);
    }

    /**
     * ¿Está ya el restaurante de ejemplo en la base?
     *
     * <p>Con el servicio durmiéndose y despertándose (D37), el cargador corre
     * en <strong>cada</strong> arranque, así que esta pregunta es lo único que
     * separa "la demo sigue como la dejé" de "la demo se regeneró sola a mitad
     * de la feria". Se mira la empresa, que es lo que de verdad se crea; el
     * usuario se comprueba también porque un reinicio cortado a medias podría
     * haber dejado uno de los dos sin el otro, y en ese caso tampoco hay que
     * generar encima.
     */
    public boolean yaCargada() {
        return empresaRepository.existsByNombre(EMPRESA)
                || usuarioRepository.existsByUsername(USUARIO_DUENIO);
    }

    /** Carga la demo si no estaba. Devuelve null si falta la clave. */
    @Transactional
    public Resumen cargarSiHaceFalta() {
        if (yaCargada()) {
            log.info("Los datos de demo ya estaban cargados, no se toca nada");
            return null;
        }
        if (claveDuenio == null || claveDuenio.isBlank()) {
            log.warn("No hay DEMO_PASSWORD: no se cargan los datos de demo. "
                    + "Define la variable en backend/.env para usar el perfil demo.");
            return null;
        }
        return generar();
    }

    /**
     * Borra la empresa de demo y la vuelve a crear. Solo toca lo que cuelga de
     * esa empresa: comprobar el id y no "vaciar las tablas" es lo que impide
     * que un día esto se lleve por delante datos de verdad.
     */
    @Transactional
    public Resumen reiniciar() {
        empresaRepository.findAll().stream()
                .filter(e -> EMPRESA.equals(e.getNombre()))
                .forEach(this::borrarEmpresa);
        return generar();
    }

    private void borrarEmpresa(Empresa empresa) {
        Long id = empresa.getId();
        // En orden de dependencia: lo que apunta a otros, primero.
        movimientoRepository.deleteByEmpresaId(id);
        alertaRepository.deleteByEmpresaId(id);
        cambioRepository.deleteByEmpresaId(id);
        loteRepository.deleteByEmpresaId(id);
        insumoRepository.deleteByEmpresaId(id);
        configuracionRepository.deleteByEmpresaId(id);
        usuarioRepository.deleteByEmpresaId(id);
        empresaRepository.delete(empresa);
        empresaRepository.flush();
    }

    // --- generación ---------------------------------------------------------

    private Resumen generar() {
        LocalDate hoy = LocalDate.now(clock);
        Random rnd = new Random(SEMILLA);

        Empresa empresa = empresaRepository.save(Empresa.builder()
                .nombre(EMPRESA)
                .email("demo@elbuensabor.pe")
                .build());
        configuracionRepository.save(ConfiguracionAlertaEmpresa.porDefecto(empresa));

        Usuario duenio = crearUsuario(empresa, USUARIO_DUENIO, "Rosa", "Huamán",
                Role.DUENO, claveDuenio);
        Usuario encargado = crearUsuario(empresa, USUARIO_ENCARGADO, "Ana", "Quispe",
                Role.ENCARGADO, claveEncargado == null || claveEncargado.isBlank()
                        ? claveDuenio : claveEncargado);

        for (Perfil perfil : CARTA) {
            Insumo insumo = crearInsumo(empresa, perfil);
            // El encargado registra las compras y el dueño las correcciones:
            // así el historial no sale con un único nombre en todas las filas.
            generarHistoria(insumo, perfil, hoy, rnd, encargado, duenio);
        }

        // Ahora sí, las fechas de vencimiento de todo lo comprado.
        aplicarVencimientos();

        // Cierra lo que ya pasó de fecha y congela su pérdida (D30).
        loteService.cerrarVencidos(hoy);

        // Las alertas de vencimiento se crean aquí y no llamando al proceso
        // diario: ese corre en REQUIRES_NEW por empresa (D18) y, al ir en otra
        // transacción, no vería nada de lo que acabamos de generar. Las de
        // stock bajo ya las fue creando el listener con cada uso.
        crearAlertasDeVencimiento(empresa, hoy);
        fecharAlertas(empresa, hoy, duenio);
        fecharHistorial(empresa);

        Resumen resumen = new Resumen(empresa.getNombre(),
                insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(empresa.getId()).size(),
                loteRepository.countByEmpresaId(empresa.getId()),
                movimientoRepository.countByEmpresaId(empresa.getId()),
                alertaRepository.countByEmpresaId(empresa.getId()));

        log.info("Datos de demo cargados: {} insumos, {} lotes, {} movimientos, {} alertas. "
                        + "Usuarios '{}' y '{}' (claves de DEMO_PASSWORD).",
                resumen.insumos(), resumen.lotes(), resumen.movimientos(), resumen.alertas(),
                USUARIO_DUENIO, USUARIO_ENCARGADO);
        return resumen;
    }

    /**
     * Cuatro semanas de compras y usos, día a día: se compra cuando el stock
     * baja del mínimo y se usa lo de un día normal, con una variación del 25 %
     * para que los números no salgan todos iguales.
     */
    private void generarHistoria(Insumo insumo, Perfil perfil, LocalDate hoy, Random rnd,
                                 Usuario encargado, Usuario duenio) {
        if (perfil.papel() == Papel.SIN_HISTORIA) {
            // Recién dado de alta: una compra y nada más. Es el caso que enseña
            // "Aún estamos aprendiendo cuánto usas".
            comprar(insumo, perfil, bd(perfil.compra()), hoy.minusDays(2), perfil.vidaUtil(), encargado);
            return;
        }

        BigDecimal stock = BigDecimal.ZERO;
        BigDecimal consumo = bd(perfil.consumoDiario());
        boolean dejaDeReponer = perfil.papel() == Papel.BAJO_MINIMO;

        for (int atras = DIAS_HISTORIA; atras >= 1; atras--) {
            LocalDate dia = hoy.minusDays(atras);
            boolean puedeReponer = !(dejaDeReponer && atras <= DIAS_SIN_REPONER);

            if (puedeReponer && stock.compareTo(bd(perfil.minimo())) < 0) {
                BigDecimal cantidad = bd(perfil.compra());
                Integer vida = vidaUtilDeLaUltimaCompra(perfil, atras);
                comprar(insumo, perfil, cantidad, dia, vida, encargado);
                stock = stock.add(cantidad);
            }

            BigDecimal uso = variar(consumo, rnd);
            if (uso.compareTo(stock) > 0) {
                uso = stock;
            }
            if (uso.signum() > 0) {
                usar(insumo, uso, dia, encargado);
                stock = stock.subtract(uso);
            }
        }

        if (perfil.papel() == Papel.SOBRECOMPRA) {
            sobrecomprar(insumo, perfil, hoy, encargado, duenio);
        }
    }

    /**
     * La última compra de cada insumo decide qué se ve hoy en Inicio: una vence
     * mañana, otras dentro de la semana. Es el único sitio donde la foto se
     * fuerza; el resto sale de la simulación.
     */
    private Integer vidaUtilDeLaUltimaCompra(Perfil perfil, int diasAtras) {
        if (perfil.vidaUtil() == null) {
            return null;
        }
        boolean esDeLosUltimosDias = diasAtras <= perfil.vidaUtil();
        if (!esDeLosUltimosDias) {
            return perfil.vidaUtil();
        }
        return switch (perfil.papel()) {
            case VENCE_MANANA -> diasAtras + 1;
            case VENCE_SEMANA -> diasAtras + 5;
            default -> perfil.vidaUtil();
        };
    }

    /**
     * Dos compras más grandes de lo que el restaurante alcanza a usar: una se
     * pierde esta semana y otra la anterior, que es lo que necesita "Qué estás
     * comprando de más" (D24) y la comparación de "Lo que se botó" (D25).
     *
     * <p>De cada una se usa la mayor parte: si se perdiera todo lo comprado, la
     * frase diría "se botaron 5 de los 5 baldes" y nadie se lo creería.
     */
    private void sobrecomprar(Insumo insumo, Perfil perfil, LocalDate hoy,
                              Usuario encargado, Usuario duenio) {
        BigDecimal grande = bd(perfil.compra()).add(bd(perfil.compra()));

        Lote estaSemana = comprar(insumo, perfil, grande, hoy.minusDays(10), 8, encargado);
        usarLote(estaSemana, grande.multiply(bd("0.6")), hoy.minusDays(6), encargado);
        mermar(estaSemana, grande.multiply(bd("0.2")), hoy.minusDays(4), duenio);

        Lote semanaAnterior = comprar(insumo, perfil, grande, hoy.minusDays(20), 8, encargado);
        usarLote(semanaAnterior, grande.multiply(bd("0.5")), hoy.minusDays(16), encargado);
        mermar(semanaAnterior, grande.multiply(bd("0.3")), hoy.minusDays(10), duenio);
    }

    // --- operaciones fechadas en el pasado ----------------------------------

    /**
     * Los servicios toman la hora del {@link Clock} y no aceptan fechas
     * pasadas: es lo correcto en producción, pero la demo necesita historia.
     * Se registra por el servicio —para que el stock, los lotes y el historial
     * queden bien— y después se corrige la fecha del movimiento.
     */
    private Lote comprar(Insumo insumo, Perfil perfil, BigDecimal cantidad, LocalDate dia,
                         Integer vidaUtil, Usuario usuario) {
        BigDecimal costo = cantidad.multiply(insumo.getCostoUnitarioReferencia())
                .setScale(2, RoundingMode.HALF_UP);

        // Nace sin fecha de vencimiento y se la ponemos al final, cuando ya se
        // han registrado todos los usos. Si naciera con su fecha real -que para
        // una compra de hace tres semanas ya pasó-, el servicio la cerraría
        // como vencida en el acto y el stock desapareceria antes de poder
        // gastarlo: el generador pedia usar algo que ya no existia.
        Lote lote = loteService.registrarCompra(
                insumo, redondear(cantidad), null, costo, dia, usuario);
        if (vidaUtil != null) {
            vencimientosPendientes.add(new Vencimiento(lote, dia.plusDays(vidaUtil)));
        }
        fechar(movimientoRepository.findByLoteIdAndTipo(lote.getId(), TipoMovimiento.COMPRA),
                dia.atTime(7, 30));
        return lote;
    }

    /** Un lote y la fecha que le toca, para ponérsela cuando ya se usó lo que se iba a usar. */
    private record Vencimiento(Lote lote, LocalDate fecha) {
    }

    private void aplicarVencimientos() {
        for (Vencimiento v : vencimientosPendientes) {
            Lote lote = loteRepository.findById(v.lote().getId()).orElseThrow();
            lote.setFechaVencimiento(v.fecha());
            loteRepository.save(lote);
        }
        vencimientosPendientes.clear();
    }

    private void usar(Insumo insumo, BigDecimal cantidad, LocalDate dia, Usuario usuario) {
        List<Movimiento> movimientos =
                movimientoService.registrarUso(insumo, redondear(cantidad), usuario);
        fechar(movimientos, dia.atTime(20, 0));
    }

    /** Uso de un lote concreto: con FEFO no se puede elegir cuál se gasta. */
    private void usarLote(Lote lote, BigDecimal cantidad, LocalDate dia, Usuario usuario) {
        Movimiento uso = movimientoService.registrarUsoDeLote(lote, redondear(cantidad), usuario);
        fechar(uso == null ? List.of() : List.of(uso), dia.atTime(20, 0));
    }

    private void mermar(Lote lote, BigDecimal cantidad, LocalDate dia, Usuario usuario) {
        Movimiento merma = movimientoService.registrarMerma(
                lote, redondear(cantidad), "se malogró", usuario);
        fechar(merma == null ? List.of() : List.of(merma), dia.atTime(9, 0));
    }

    private void fechar(List<Movimiento> movimientos, LocalDateTime momento) {
        movimientos.forEach(m -> m.setFecha(momento));
        movimientoRepository.saveAll(movimientos);
    }

    private void crearAlertasDeVencimiento(Empresa empresa, LocalDate hoy) {
        int diasAviso = diasAvisoDe(empresa);
        loteRepository.vigentesQueVencenHasta(empresa.getId(), hoy, hoy.plusDays(diasAviso))
                .forEach(lote -> alertaService.crearVencePronto(lote, diasAviso, hoy));
    }

    private int diasAvisoDe(Empresa empresa) {
        return configuracionRepository.findByEmpresaId(empresa.getId())
                .map(ConfiguracionAlertaEmpresa::getDiasAvisoVencimiento)
                .orElse(7);
    }

    /**
     * Las alertas acaban de crearse, así que todas nacerían hoy. Se les pone la fecha en que de verdad habrían saltado: el día en que
     * el lote entró en la ventana de aviso, a las 00:05 como el job (D18).
     */
    private void fecharAlertas(Empresa empresa, LocalDate hoy, Usuario duenio) {
        int diasAviso = diasAvisoDe(empresa);

        List<Alerta> alertas = alertaRepository.findByEmpresaIdOrderByCreatedAtDesc(empresa.getId());
        for (Alerta alerta : alertas) {
            Lote lote = alerta.getLote();
            if (lote == null || lote.getFechaVencimiento() == null) {
                continue;
            }
            LocalDate nacio = switch (alerta.getTipo()) {
                case VENCE_PRONTO -> lote.getFechaVencimiento().minusDays(diasAviso);
                case VENCIDO -> lote.getFechaVencimiento().plusDays(1);
                default -> null;
            };
            if (nacio == null) {
                continue;
            }
            // Nunca antes de que el lote existiera ni después de hoy.
            if (nacio.isBefore(lote.getFechaRegistro())) {
                nacio = lote.getFechaRegistro();
            }
            if (nacio.isAfter(hoy)) {
                nacio = hoy;
            }
            alerta.setCreatedAt(nacio.atTime(0, 5));

            // Un aviso de algo que venció hace más de una semana y sigue en
            // pantalla no es creíble: alguien lo habría despachado. Se deja
            // descartado, con la fecha en que se habría hecho.
            boolean viejaYVencida = alerta.getTipo() == TipoAlerta.VENCIDO
                    && lote.getFechaVencimiento().isBefore(hoy.minusDays(7));
            if (viejaYVencida) {
                alerta.resolver(EstadoAlerta.DESCARTADA, duenio, nacio.atTime(8, 0));
            }
        }
        alertaRepository.saveAll(alertas);
    }

    /**
     * El historial también nace hoy, y en pantalla quedaba "Registró la compra
     * de vinagre" con la fecha de hoy al lado de un lote comprado hace tres
     * semanas. Cada alta se fecha el día en que se registró su lote.
     */
    private void fecharHistorial(Empresa empresa) {
        Map<Long, LocalDate> registroDeLote = loteRepository.findByEmpresaId(empresa.getId())
                .stream()
                .collect(Collectors.toMap(Lote::getId, Lote::getFechaRegistro));

        List<CambioRegistro> cambios = cambioRepository
                .findByEmpresaIdOrderByFechaDesc(empresa.getId());
        for (CambioRegistro cambio : cambios) {
            if (cambio.getTipoEntidad() != TipoEntidad.LOTE) {
                continue;
            }
            LocalDate dia = registroDeLote.get(cambio.getEntidadId());
            if (dia != null) {
                cambio.setFecha(dia.atTime(7, 30));
            }
        }
        cambioRepository.saveAll(cambios);
    }

    // --- utilidades ---------------------------------------------------------

    private Usuario crearUsuario(Empresa empresa, String username, String nombre, String apellido,
                                 Role rol, String clave) {
        return usuarioRepository.save(Usuario.builder()
                .username(username)
                .email(username + "@elbuensabor.pe")
                .passwordHash(passwordEncoder.encode(clave))
                .firstName(nombre).lastName(apellido)
                .role(rol).enabled(true).empresa(empresa)
                .build());
    }

    private Insumo crearInsumo(Empresa empresa, Perfil perfil) {
        Insumo insumo = insumoRepository.save(Insumo.builder()
                .codigo(empresa.siguienteCodigoInsumo())
                .nombre(perfil.nombre())
                .unidad(perfil.unidad())
                .minimo(bd(perfil.minimo()))
                .costoUnitarioReferencia(bd(perfil.costo()))
                .activo(true)
                .empresa(empresa)
                .build());
        empresaRepository.save(empresa);
        return insumo;
    }

    /** ±25 % sobre el consumo de un día normal, con la semilla fija. */
    private static BigDecimal variar(BigDecimal base, Random rnd) {
        double factor = 0.75 + rnd.nextDouble() * 0.5;
        return redondear(base.multiply(BigDecimal.valueOf(factor)));
    }

    private static BigDecimal redondear(BigDecimal valor) {
        BigDecimal redondeado = valor.setScale(1, RoundingMode.HALF_UP);
        return redondeado.signum() <= 0 ? BigDecimal.ZERO : redondeado;
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    /** Para la prueba que recorre los datos generados. */
    public List<Insumo> insumosDeLaDemo() {
        return empresaRepository.findAll().stream()
                .filter(e -> EMPRESA.equals(e.getNombre()))
                .findFirst()
                .map(e -> insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(e.getId()))
                .orElse(new ArrayList<>());
    }
}
