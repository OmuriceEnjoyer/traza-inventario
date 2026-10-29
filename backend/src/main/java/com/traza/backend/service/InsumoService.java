package com.traza.backend.service;

import com.traza.backend.entity.*;
import com.traza.backend.event.StockChangedEvent;
import com.traza.backend.exception.BadRequestException;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.InsumoRepository;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InsumoService {

    /** Ventana para "los mas usados" de la pantalla de 3 toques. */
    private static final int DIAS_FRECUENTES = 30;
    private static final int CANTIDADES_FRECUENTES = 3;

    private final InsumoRepository insumoRepository;
    private final LoteRepository loteRepository;
    private final MovimientoRepository movimientoRepository;
    private final EmpresaRepository empresaRepository;
    private final HistorialService historialService;
    private final AlertaService alertaService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional
    public Insumo crear(String nombre, Unidad unidad, BigDecimal minimo,
                        BigDecimal costoUnitarioReferencia, Usuario usuario) {
        if (costoUnitarioReferencia == null || costoUnitarioReferencia.signum() <= 0) {
            // D16: sin costo de referencia, las cifras en soles de Compras
            // saldrían en 0 sin que nadie entienda por qué.
            throw new BadRequestException("El costo unitario de referencia debe ser mayor a 0");
        }

        Empresa empresa = empresaRepository.findByIdParaCodigo(usuario.getEmpresa().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa no encontrada"));

        Insumo insumo = insumoRepository.save(Insumo.builder()
                .codigo(empresa.siguienteCodigoInsumo())
                .nombre(nombre)
                .unidad(unidad)
                .minimo(minimo == null ? BigDecimal.ZERO : minimo)
                .costoUnitarioReferencia(costoUnitarioReferencia)
                .activo(true)
                .empresa(empresa)
                .build());
        empresaRepository.save(empresa);

        historialService.registrarCreacion(TipoEntidad.INSUMO, insumo.getId(), insumo.getCodigo(),
                empresa, usuario, insumo.getNombre());

        // Un insumo nace con 0 y casi siempre con un minimo por encima: eso ya
        // es stock bajo, y esperar al proceso de las 00:05 para decirlo seria
        // avisar manana de algo que pasa ahora (D40).
        avisarDelStock(insumo, usuario);
        return insumo;
    }

    /** Cada campo que cambia deja su propia fila de historial (E7 #3). */
    @Transactional
    public Insumo editar(Long id, String nombre, Unidad unidad, BigDecimal minimo,
                         BigDecimal costoUnitarioReferencia, Usuario usuario) {
        Insumo insumo = obtener(id, usuario.getEmpresa().getId());

        HistorialService.Edicion edicion = historialService.edicionDe(
                TipoEntidad.INSUMO, insumo.getId(), insumo.getCodigo(),
                insumo.getEmpresa(), usuario);

        edicion.campo("Nombre", insumo.getNombre(), nombre)
                .campo("Unidad", insumo.getUnidad(), unidad)
                .campo("Mínimo", insumo.getMinimo(), minimo)
                .campo("Costo de referencia", insumo.getCostoUnitarioReferencia(), costoUnitarioReferencia);

        insumo.setNombre(nombre);
        insumo.setUnidad(unidad);
        insumo.setMinimo(minimo);
        insumo.setCostoUnitarioReferencia(costoUnitarioReferencia);

        edicion.guardar();
        Insumo guardado = insumoRepository.save(insumo);

        // Subir el minimo deja al insumo por debajo sin que nadie lo mueva, y
        // bajarlo puede resolver una alerta que ya no toca (D40).
        avisarDelStock(guardado, usuario);
        return guardado;
    }

    /**
     * Revisa el stock contra el minimo sin que haya habido un movimiento. Es
     * el mismo evento que publican las compras y los usos, asi que lo atiende
     * el mismo listener y la alerta sale igual.
     */
    private void avisarDelStock(Insumo insumo, Usuario usuario) {
        eventPublisher.publishEvent(
                new StockChangedEvent(insumo, usuario, LocalDateTime.now(clock)));
    }

    /**
     * Baja lógica (D12): un borrado real rompería el historial y las cifras de
     * Compras, que mencionan insumos pasados.
     */
    @Transactional
    public void desactivar(Long id, Usuario usuario) {
        Insumo insumo = obtener(id, usuario.getEmpresa().getId());

        BigDecimal queda = loteRepository
                .findByInsumoIdAndEstadoOrderByFechaVencimientoAsc(insumo.getId(), EstadoLote.VIGENTE)
                .stream()
                .map(Lote::getCantidadRestante)
                .filter(c -> c.signum() > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (queda.signum() > 0) {
            // El mensaje sale tal cual en pantalla: tiene que decir que hacer,
            // no nombrar un "lote", que es palabra nuestra y no de la cocina.
            throw new ConflictException(
                    "Todavía quedan %s %s. Úsalos o anótalos como merma antes de dejar de usarlo."
                            .formatted(queda.stripTrailingZeros().toPlainString(),
                                    insumo.getUnidad().etiqueta(queda)));
        }

        insumo.setActivo(false);
        insumoRepository.save(insumo);

        // Sus avisos dejan de aplicar: no se puede comprar lo que ya no se
        // vende, y un aviso que no se puede resolver solo ensucia la lista
        // hasta que alguien lo marque a mano (D42).
        alertaService.descartarLasDe(insumo, usuario, LocalDateTime.now(clock));
        historialService.registrarEliminacion(TipoEntidad.INSUMO, insumo.getId(), insumo.getCodigo(),
                insumo.getEmpresa(), usuario, insumo.getNombre());
    }

    @Transactional(readOnly = true)
    public Insumo obtener(Long id, Long empresaId) {
        return insumoRepository.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Insumo con id=" + id + " no encontrado en su empresa"));
    }

    @Transactional(readOnly = true)
    public List<Insumo> activosDe(Long empresaId) {
        return insumoRepository.findByEmpresaIdAndActivoTrueOrderByNombreAsc(empresaId);
    }

    @Transactional(readOnly = true)
    public List<Insumo> buscar(Long empresaId, String texto) {
        if (texto == null || texto.isBlank()) {
            return activosDe(empresaId);
        }
        return insumoRepository.buscar(empresaId, texto.trim());
    }

    /** Detalle de un insumo con sus lotes y sus ultimos movimientos. */
    @Transactional(readOnly = true)
    public Detalle detalleDe(Long id, Long empresaId) {
        Insumo insumo = obtener(id, empresaId);
        return new Detalle(
                insumo,
                loteRepository.findByInsumoIdOrderByFechaVencimientoAsc(insumo.getId()),
                movimientoRepository.findTop20ByInsumoIdOrderByFechaDesc(insumo.getId()));
    }

    @Transactional(readOnly = true)
    public List<Lote> lotesDe(Long id, Long empresaId, EstadoLote estado) {
        Insumo insumo = obtener(id, empresaId);
        return estado == null
                ? loteRepository.findByInsumoIdOrderByFechaVencimientoAsc(insumo.getId())
                : loteRepository.findByInsumoIdAndEstadoOrderByFechaVencimientoAsc(insumo.getId(), estado);
    }

    /**
     * Los insumos que alimentan la pantalla de 3 toques: los mas movidos de los
     * ultimos 30 dias primero, cada uno con las 3 cantidades de compra y las 3
     * de uso que mas se repiten. El que nunca se ha tocado va al final, por nombre.
     */
    @Transactional(readOnly = true)
    public List<Frecuente> frecuentes(Long empresaId, int limite) {
        LocalDateTime desde = LocalDateTime.now(clock).minusDays(DIAS_FRECUENTES);

        Map<Long, Long> usosPorInsumo = new LinkedHashMap<>();
        for (Object[] fila : movimientoRepository.masUsadosDesde(empresaId, desde)) {
            usosPorInsumo.put((Long) fila[0], (Long) fila[1]);
        }

        return activosDe(empresaId).stream()
                .sorted(Comparator
                        .comparingLong((Insumo i) -> -usosPorInsumo.getOrDefault(i.getId(), 0L))
                        .thenComparing(Insumo::getNombre))
                .limit(limite)
                .map(i -> new Frecuente(
                        i,
                        frecuentesDe(movimientoRepository.cantidadesDeCompraFrecuentes(i.getId()),
                                i.getUnidad()),
                        frecuentesDe(movimientoRepository.cantidadesDeUsoFrecuentes(i.getId()),
                                i.getUnidad())))
                .toList();
    }

    /**
     * Las cantidades que mas se repiten, o el relleno por defecto (D32) cuando
     * el insumo todavia no tiene historia: la columna 2 de la pantalla de 3
     * toques no puede salir vacia, porque entonces el unico camino es teclear.
     */
    private List<BigDecimal> frecuentesDe(List<Object[]> filas, Unidad unidad) {
        List<BigDecimal> cantidades = filas.stream()
                .map(fila -> (BigDecimal) fila[0])
                .limit(CANTIDADES_FRECUENTES)
                .toList();
        // El relleno lo decide la unidad (D38): nadie compra 1 gramo.
        return cantidades.isEmpty() ? unidad.getCantidadesSugeridas() : cantidades;
    }

    public record Detalle(Insumo insumo, List<Lote> lotes, List<Movimiento> ultimosMovimientos) {
    }

    public record Frecuente(Insumo insumo,
                           List<BigDecimal> cantidadesFrecuentes,
                           List<BigDecimal> cantidadesUsoFrecuentes) {
    }
}
