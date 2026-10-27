package com.traza.backend.service;

import com.traza.backend.entity.*;
import com.traza.backend.event.StockChangedEvent;
import com.traza.backend.exception.BadRequestException;
import com.traza.backend.exception.InsufficientStockException;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Compras, usos, mermas y ajustes.
 *
 * <p>Toda operación captura <strong>una sola marca de tiempo</strong> y la usa
 * para el movimiento y para la alerta que cierre (D14): dos {@code now()}
 * seguidos pueden dejar la resolución unos milisegundos después del movimiento
 * y tumbar comparaciones que nadie vuelve a mirar.
 */
@Service
@RequiredArgsConstructor
public class MovimientoService {

    private final MovimientoRepository movimientoRepository;
    private final LoteRepository loteRepository;
    private final AlertaService alertaService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // --- uso ---------------------------------------------------------------

    public List<Movimiento> registrarUso(Insumo insumo, BigDecimal cantidad, Usuario usuario) {
        return registrarUso(insumo, cantidad, usuario, null);
    }

    /**
     * Consume una cantidad del insumo repartiéndola entre sus lotes por FEFO:
     * primero lo que vence antes. Graba un movimiento por cada lote tocado.
     */
    @Transactional
    public List<Movimiento> registrarUso(Insumo insumo, BigDecimal cantidad,
                                         Usuario usuario, Alerta alertaOrigen) {
        exigirPositiva(cantidad);
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate hoy = ahora.toLocalDate();

        List<Lote> lotes = loteRepository.vigentesParaConsumo(insumo.getId(), hoy);
        BigDecimal disponible = lotes.stream()
                .map(Lote::getCantidadRestante)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (disponible.compareTo(cantidad) < 0) {
            throw new InsufficientStockException(insumo.getNombre(), insumo.getUnidad(), disponible);
        }

        List<Movimiento> movimientos = new ArrayList<>();
        BigDecimal porCubrir = cantidad;

        for (Lote lote : lotes) {
            if (porCubrir.signum() <= 0) {
                break;
            }
            BigDecimal deEsteLote = porCubrir.min(lote.getCantidadRestante());
            movimientos.add(descontarDelLote(lote, deEsteLote, TipoMovimiento.USO,
                    usuario, ahora, null, alertaOrigen));
            porCubrir = porCubrir.subtract(deEsteLote);
        }

        return movimientos;
    }

    public Movimiento registrarUsoDeLote(Lote lote, BigDecimal cantidad, Usuario usuario) {
        return registrarUsoDeLote(lote, cantidad, usuario, null);
    }

    /** "Ya la usé" sobre un lote concreto, sin pasar por FEFO. */
    @Transactional
    public Movimiento registrarUsoDeLote(Lote lote, BigDecimal cantidad,
                                         Usuario usuario, Alerta alertaOrigen) {
        exigirVigente(lote, "usar");
        BigDecimal aUsar = cantidad == null ? lote.getCantidadRestante() : cantidad;
        exigirPositiva(aUsar);
        if (aUsar.compareTo(lote.getCantidadRestante()) > 0) {
            throw new InsufficientStockException(
                    lote.getInsumo().getNombre(), lote.getInsumo().getUnidad(), lote.getCantidadRestante());
        }
        return descontarDelLote(lote, aUsar, TipoMovimiento.USO, usuario,
                LocalDateTime.now(clock), null, alertaOrigen);
    }

    // --- merma -------------------------------------------------------------

    public Movimiento registrarMerma(Lote lote, BigDecimal cantidad, String motivo, Usuario usuario) {
        return registrarMerma(lote, cantidad, motivo, usuario, null);
    }

    /**
     * "Se malogró". Siempre sobre un lote concreto, nunca por FEFO: el usuario
     * señala el balde que se malogró.
     *
     * <p>Si el lote <strong>ya estaba cerrado</strong> —lo normal, porque la
     * alerta de vencido ofrece este mismo botón— no se graba movimiento: esa
     * pérdida ya se contabilizó al vencer el lote, y volver a anotarla sería
     * contarla dos veces (D17, D30). Devuelve {@code null} en ese caso.
     */
    @Transactional
    public Movimiento registrarMerma(Lote lote, BigDecimal cantidad, String motivo,
                                     Usuario usuario, Alerta alertaOrigen) {
        if (lote.estaCerrado()) {
            return null;
        }
        BigDecimal aMermar = cantidad == null ? lote.getCantidadRestante() : cantidad;
        exigirPositiva(aMermar);
        if (aMermar.compareTo(lote.getCantidadRestante()) > 0) {
            throw new InsufficientStockException(
                    lote.getInsumo().getNombre(), lote.getInsumo().getUnidad(), lote.getCantidadRestante());
        }
        return descontarDelLote(lote, aMermar, TipoMovimiento.MERMA, usuario,
                LocalDateTime.now(clock), motivo, alertaOrigen);
    }

    // --- acciones de un toque desde el panel de Alertas ---------------------

    /**
     * "Ya la usé" desde una alerta. El movimiento y la resolución de la alerta
     * comparten marca de tiempo (D14), y la alerta se cierra aunque el lote no
     * llegue a cero: el usuario ya respondió al aviso.
     */
    @Transactional
    public ResultadoAccion resolverUsando(Alerta alerta, BigDecimal cantidad, Usuario usuario) {
        Lote lote = exigirLoteDeLaAlerta(alerta, "Ya la usé");
        Movimiento movimiento = registrarUsoDeLote(lote, cantidad, usuario, alerta);
        alertaService.resolver(alerta, EstadoAlerta.RESUELTA_USADA, usuario, movimiento.getFecha());
        return new ResultadoAccion(movimiento, true);
    }

    /**
     * "Se malogró" desde una alerta. Si el lote ya estaba cerrado —el caso más
     * frecuente, porque la alerta de vencido ofrece este botón— la pérdida ya
     * se contó al vencer (D30): solo se cierra la alerta.
     */
    @Transactional
    public ResultadoAccion resolverMermando(Alerta alerta, BigDecimal cantidad, Usuario usuario) {
        Lote lote = exigirLoteDeLaAlerta(alerta, "Se malogró");
        Movimiento movimiento = registrarMerma(lote, cantidad, "se malogró", usuario, alerta);
        LocalDateTime ahora = movimiento != null ? movimiento.getFecha() : LocalDateTime.now(clock);
        alertaService.resolver(alerta, EstadoAlerta.RESUELTA_MERMA, usuario, ahora);
        return new ResultadoAccion(movimiento, movimiento != null);
    }

    private static Lote exigirLoteDeLaAlerta(Alerta alerta, String accion) {
        if (alerta.getLote() == null) {
            throw new BadRequestException(
                    "\"%s\" solo aplica a una alerta de vencimiento, que apunta a un lote concreto"
                            .formatted(accion));
        }
        return alerta.getLote();
    }

    /** @param movimientoCreado false cuando el lote ya estaba cerrado (D30) */
    public record ResultadoAccion(Movimiento movimiento, boolean movimientoCreado) {
    }

    // --- compra y ajustes ---------------------------------------------------

    @Transactional
    public Movimiento registrarCompra(Lote lote, Usuario usuario, LocalDateTime ahora) {
        return movimientoRepository.save(Movimiento.builder()
                .empresa(lote.getEmpresa())
                .insumo(lote.getInsumo())
                .lote(lote)
                .tipo(TipoMovimiento.COMPRA)
                .cantidad(lote.getCantidadInicial())
                .valorizado(lote.valorizar(lote.getCantidadInicial()))
                .usuario(usuario)
                .fecha(ahora)
                .build());
    }

    /**
     * Corrección de la cantidad de un lote (E7 #1). El signo lo da el tipo y no
     * la cantidad, que siempre es positiva (D19).
     */
    @Transactional
    public Movimiento registrarAjuste(Lote lote, BigDecimal anterior, BigDecimal nueva,
                                      Usuario usuario, LocalDateTime ahora) {
        int comparacion = nueva.compareTo(anterior);
        if (comparacion == 0) {
            return null;
        }
        BigDecimal diferencia = nueva.subtract(anterior).abs();
        TipoMovimiento tipo = comparacion > 0
                ? TipoMovimiento.AJUSTE_ENTRADA
                : TipoMovimiento.AJUSTE_SALIDA;

        Movimiento movimiento = movimientoRepository.save(Movimiento.builder()
                .empresa(lote.getEmpresa())
                .insumo(lote.getInsumo())
                .lote(lote)
                .tipo(tipo)
                .cantidad(diferencia)
                .valorizado(lote.valorizar(diferencia))
                .usuario(usuario)
                .fecha(ahora)
                .nota("Corrección de cantidad")
                .build());

        lote.setCantidadRestante(nueva);
        agotarSiVacio(lote, usuario, ahora);
        loteRepository.save(lote);
        return movimiento;
    }

    // --- interno ------------------------------------------------------------

    private Movimiento descontarDelLote(Lote lote, BigDecimal cantidad, TipoMovimiento tipo,
                                        Usuario usuario, LocalDateTime ahora, String nota,
                                        Alerta alertaOrigen) {
        Movimiento movimiento = movimientoRepository.save(Movimiento.builder()
                .empresa(lote.getEmpresa())
                .insumo(lote.getInsumo())
                .lote(lote)
                .tipo(tipo)
                .cantidad(cantidad)
                .valorizado(lote.valorizar(cantidad))
                .usuario(usuario)
                .alertaOrigen(alertaOrigen)
                .fecha(ahora)
                .nota(nota)
                .build());

        lote.setCantidadRestante(lote.getCantidadRestante().subtract(cantidad));

        if (lote.getCantidadRestante().signum() <= 0) {
            // Una merma que vacía el lote lo deja MERMADO; un uso, AGOTADO.
            EstadoLote motivo = tipo == TipoMovimiento.MERMA
                    ? EstadoLote.MERMADO
                    : EstadoLote.AGOTADO;
            lote.cerrar(motivo, ahora);
            alertaService.cerrarAlertasDeLote(lote,
                    tipo == TipoMovimiento.MERMA ? EstadoAlerta.RESUELTA_MERMA : EstadoAlerta.RESUELTA_USADA,
                    usuario, ahora);
        }
        loteRepository.save(lote);
        // El listener revisa si el insumo cruzo su minimo, con esta misma marca.
        eventPublisher.publishEvent(new StockChangedEvent(lote.getInsumo(), usuario, ahora));
        return movimiento;
    }

    /** D15 también por la vía del ajuste: un lote que baja a 0 cierra su alerta. */
    private void agotarSiVacio(Lote lote, Usuario usuario, LocalDateTime ahora) {
        if (lote.getCantidadRestante().signum() <= 0 && !lote.estaCerrado()) {
            lote.cerrar(EstadoLote.AGOTADO, ahora);
            alertaService.cerrarAlertasDeLote(lote, EstadoAlerta.RESUELTA_USADA, usuario, ahora);
        }
    }

    private static void exigirPositiva(BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new BadRequestException("La cantidad debe ser mayor a 0");
        }
    }

    private static void exigirVigente(Lote lote, String accion) {
        if (lote.estaCerrado()) {
            throw new BadRequestException(
                    "No se puede %s el lote %s porque ya está %s"
                            .formatted(accion, lote.codigoVisible(), lote.getEstado().name().toLowerCase()));
        }
    }
}
