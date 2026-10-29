package com.traza.backend.service;

import com.traza.backend.domain.FechasUtil;
import com.traza.backend.entity.*;
import com.traza.backend.repository.AlertaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Ciclo de vida de las alertas: crearlas, cerrarlas con su resultado y
 * reevaluarlas cuando cambia el lote.
 *
 * <p>En esta fase no hay disparo automático ni {@code @Scheduled}: la F3 se
 * limita a llamar a estos métodos desde el job y desde el listener (D18).
 */
@Service
@RequiredArgsConstructor
public class AlertaService {

    private final AlertaRepository alertaRepository;
    private final Clock clock;

    // --- creación ----------------------------------------------------------

    /**
     * Crea la alerta de "vence pronto" si el lote entra en la ventana de aviso
     * y no hay ya una activa para ese lote (anti-duplicado).
     */
    @Transactional
    public Alerta crearVencePronto(Lote lote, int diasAviso, LocalDate hoy) {
        if (yaHayActiva(lote, TipoAlerta.VENCE_PRONTO)) {
            return null;
        }
        String etiqueta = FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), hoy);
        return alertaRepository.save(nueva(lote, TipoAlerta.VENCE_PRONTO,
                "%s: %s · %s · úsala primero".formatted(
                        etiqueta, lote.getInsumo().getNombre(), cantidadConUnidad(lote))));
    }

    @Transactional
    public Alerta crearVencido(Lote lote, LocalDate hoy) {
        if (yaHayActiva(lote, TipoAlerta.VENCIDO)) {
            return null;
        }
        String etiqueta = FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), hoy);
        return alertaRepository.save(nueva(lote, TipoAlerta.VENCIDO,
                "%s: %s · %s · ya no cuenta como stock".formatted(
                        etiqueta, lote.getInsumo().getNombre(), cantidadConUnidad(lote))));
    }

    @Transactional
    public Alerta crearStockBajo(Insumo insumo, BigDecimal stock) {
        if (alertaRepository.existsByInsumoIdAndTipoAndEstado(
                insumo.getId(), TipoAlerta.STOCK_BAJO, EstadoAlerta.ACTIVA)) {
            return null;
        }
        Alerta alerta = Alerta.builder()
                .empresa(insumo.getEmpresa())
                .insumo(insumo)
                .tipo(TipoAlerta.STOCK_BAJO)
                .estado(EstadoAlerta.ACTIVA)
                .mensaje("Stock bajo: %s · Quedan %s · tu mínimo es %s".formatted(
                        insumo.getNombre(),
                        cantidadConUnidad(stock, insumo.getUnidad()),
                        cantidadConUnidad(insumo.getMinimo(), insumo.getUnidad())))
                .createdAt(LocalDateTime.now(clock))
                .build();
        return alertaRepository.save(alerta);
    }

    // --- consulta ----------------------------------------------------------

    @Transactional(readOnly = true)
    public Alerta obtener(Long id, Long empresaId) {
        return alertaRepository.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new com.traza.backend.exception.ResourceNotFoundException(
                        "Alerta con id=" + id + " no encontrada en su empresa"));
    }

    @Transactional(readOnly = true)
    public List<Alerta> listar(Long empresaId, EstadoAlerta estado) {
        return estado == null
                ? alertaRepository.findByEmpresaIdOrderByCreatedAtDesc(empresaId)
                : alertaRepository.findByEmpresaIdAndEstadoOrderByCreatedAtDesc(empresaId, estado);
    }

    // --- cierre ------------------------------------------------------------

    /**
     * D15: cuando un lote avisado llega a 0 por cualquier vía —FEFO, uso de ese
     * lote concreto o un ajuste de corrección— su alerta se cierra en la misma
     * transacción. Sin esto quedarían alertas apuntando a lotes que ya no
     * existen, y el panel de Alertas diría una cosa y el stock otra.
     */
    @Transactional
    public void cerrarAlertasDeLote(Lote lote, EstadoAlerta resultado,
                                    Usuario usuario, LocalDateTime ahora) {
        List<Alerta> activas = alertaRepository.findByLoteIdAndEstado(lote.getId(), EstadoAlerta.ACTIVA);
        activas.forEach(a -> a.resolver(resultado, usuario, ahora));
        alertaRepository.saveAll(activas);
    }

    /**
     * Cierra UNA alerta con su resultado. La marca de tiempo la da quien llama,
     * para que coincida con la del movimiento que la resolvió (D14).
     */
    @Transactional
    public Alerta resolver(Alerta alerta, EstadoAlerta resultado, Usuario usuario, LocalDateTime ahora) {
        alerta.resolver(resultado, usuario, ahora);
        return alertaRepository.save(alerta);
    }

    /**
     * Vuelve a dejar pendientes las alertas que ese movimiento había resuelto:
     * se deshizo lo que las cerró.
     *
     * <p>Son las del lote que se cerraron en el mismo instante que el
     * movimiento (D14: comparten marca de tiempo) y, si el movimiento nació de
     * tocar el botón de una alerta, también esa.
     */
    @Transactional
    public void reabrirLasResueltasPor(Movimiento movimiento, LocalDateTime ahora) {
        List<Alerta> candidatas = new ArrayList<>(
                alertaRepository.findByLoteId(movimiento.getLote().getId()));
        if (movimiento.getAlertaOrigen() != null) {
            candidatas.add(movimiento.getAlertaOrigen());
        }
        List<Alerta> reabiertas = candidatas.stream()
                .filter(a -> !a.estaActiva())
                .filter(a -> a.getFechaResolucion() != null
                        && !a.getFechaResolucion().isBefore(movimiento.getFecha()))
                .peek(Alerta::reabrir)
                .toList();
        alertaRepository.saveAll(reabiertas);
    }

    /**
     * "Descartar" desde el panel: la alerta pasa a DESCARTADA pero
     * <strong>no se borra</strong>. Borrarla en duro rompería el historial y
     * las cifras que miran alertas pasadas, y haría imposible distinguir "la
     * descarté" de "nunca existió".
     */
    @Transactional
    public Alerta descartar(Alerta alerta, Usuario usuario, LocalDateTime ahora) {
        return resolver(alerta, EstadoAlerta.DESCARTADA, usuario, ahora);
    }

    /**
     * Al dar de baja un insumo, sus avisos pendientes dejan de tener sentido:
     * no se puede comprar lo que ya no se vende (D42). Se cierran como
     * DESCARTADA, que es justo eso: dejo de aplicar.
     */
    @Transactional
    public int descartarLasDe(Insumo insumo, Usuario usuario, LocalDateTime ahora) {
        List<Alerta> activas = alertaRepository.findByInsumoIdAndEstado(
                insumo.getId(), EstadoAlerta.ACTIVA);
        activas.forEach(a -> a.resolver(EstadoAlerta.DESCARTADA, usuario, ahora));
        alertaRepository.saveAll(activas);
        return activas.size();
    }

    @Transactional
    public Alerta marcarLeida(Alerta alerta, LocalDateTime ahora) {
        alerta.marcarComoLeida(ahora);
        return alertaRepository.save(alerta);
    }

    /** El lote venció sin que nadie tocara su alerta. */
    @Transactional
    public void expirarAlertasDeLote(Lote lote, LocalDateTime ahora) {
        List<Alerta> activas = alertaRepository.findByLoteIdAndEstado(lote.getId(), EstadoAlerta.ACTIVA);
        activas.stream()
                .filter(a -> a.getTipo() == TipoAlerta.VENCE_PRONTO)
                .forEach(a -> a.resolver(EstadoAlerta.EXPIRADA, null, ahora));
        alertaRepository.saveAll(activas);
    }

    /** Auto-resolución: el insumo volvió a estar en su mínimo o por encima. */
    @Transactional
    public void resolverStockBajoSiRepuesto(Insumo insumo, BigDecimal stock, LocalDateTime ahora) {
        if (com.traza.backend.domain.StockCalculator.estaBajoElMinimo(stock, insumo.getMinimo())) {
            return;
        }
        List<Alerta> activas = alertaRepository.findByInsumoIdAndTipoAndEstado(
                insumo.getId(), TipoAlerta.STOCK_BAJO, EstadoAlerta.ACTIVA);
        activas.forEach(a -> a.resolver(EstadoAlerta.RESUELTA_REPUESTA, null, ahora));
        alertaRepository.saveAll(activas);
    }

    // --- reevaluación al cambiar la fecha (D21) ----------------------------

    /**
     * D21: corregir la fecha de vencimiento también corrige los avisos. Si el
     * lote sale de la ventana, su alerta se descarta; si entra, se crea. Sin
     * esto la corrección arregla el dato pero deja el aviso viejo en pantalla.
     */
    @Transactional
    public void reevaluarPorCambioDeFecha(Lote lote, int diasAviso,
                                          LocalDate hoy, LocalDateTime ahora) {
        List<Alerta> activas = alertaRepository.findByLoteIdAndEstado(lote.getId(), EstadoAlerta.ACTIVA);

        if (lote.getEstado() != EstadoLote.VIGENTE) {
            return;
        }

        Long dias = FechasUtil.diasParaVencer(lote.getFechaVencimiento(), hoy);
        boolean dentroDeLaVentana = dias != null && dias >= 0 && dias <= diasAviso;

        if (dentroDeLaVentana) {
            boolean yaAvisado = activas.stream().anyMatch(a -> a.getTipo() == TipoAlerta.VENCE_PRONTO);
            if (!yaAvisado) {
                crearVencePronto(lote, diasAviso, hoy);
            }
            return;
        }

        // Se alejó la fecha (o se quitó): el aviso ya no aplica.
        activas.stream()
                .filter(a -> a.getTipo() == TipoAlerta.VENCE_PRONTO || a.getTipo() == TipoAlerta.VENCIDO)
                .forEach(a -> a.resolver(EstadoAlerta.DESCARTADA, null, ahora));
        alertaRepository.saveAll(activas);
    }

    // --- helpers -----------------------------------------------------------

    private boolean yaHayActiva(Lote lote, TipoAlerta tipo) {
        return alertaRepository.existsByLoteIdAndTipoAndEstado(lote.getId(), tipo, EstadoAlerta.ACTIVA);
    }

    private Alerta nueva(Lote lote, TipoAlerta tipo, String mensaje) {
        return Alerta.builder()
                .empresa(lote.getEmpresa())
                .insumo(lote.getInsumo())
                .lote(lote)
                .tipo(tipo)
                .estado(EstadoAlerta.ACTIVA)
                .mensaje(mensaje)
                .createdAt(LocalDateTime.now(clock))
                .build();
    }

    private static String cantidadConUnidad(Lote lote) {
        return cantidadConUnidad(lote.getCantidadRestante(), lote.getInsumo().getUnidad());
    }

    private static String cantidadConUnidad(BigDecimal cantidad, Unidad unidad) {
        return "%s %s".formatted(
                cantidad.stripTrailingZeros().toPlainString(), unidad.etiqueta(cantidad));
    }
}
