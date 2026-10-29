package com.traza.backend.service;

import com.traza.backend.domain.FechasUtil;
import com.traza.backend.entity.*;
import com.traza.backend.exception.BadRequestException;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.LoteRepository;
import com.traza.backend.repository.MovimientoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoteService {

    private final LoteRepository loteRepository;
    private final MovimientoRepository movimientoRepository;
    private final EmpresaRepository empresaRepository;
    private final MovimientoService movimientoService;
    private final AlertaService alertaService;
    private final HistorialService historialService;
    private final StockService stockService;
    private final InsumoService insumoService;
    private final Clock clock;

    /**
     * Registrar una compra de algo que todavia no esta en la lista: el insumo
     * y el lote nacen en la misma transaccion (D39). Si la compra falla, el
     * insumo no se queda suelto, que era lo que pasaba cuando la pantalla
     * creaba el insumo por su cuenta y luego el usuario cancelaba.
     */
    @Transactional
    public Lote registrarCompraDeInsumoNuevo(String nombre, Unidad unidad, BigDecimal minimo,
                                             BigDecimal costoUnitarioReferencia,
                                             BigDecimal cantidad, LocalDate fechaVencimiento,
                                             BigDecimal costoTotal, LocalDate fechaRegistro,
                                             Usuario usuario) {
        Insumo insumo = insumoService.crear(nombre, unidad, minimo, costoUnitarioReferencia,
                usuario);
        return registrarCompra(insumo, cantidad, fechaVencimiento, costoTotal, fechaRegistro,
                usuario);
    }

    /** Registrar una compra: nace el lote y su movimiento COMPRA. */
    @Transactional
    public Lote registrarCompra(Insumo insumo, BigDecimal cantidad, LocalDate fechaVencimiento,
                                BigDecimal costoTotal, LocalDate fechaRegistro, Usuario usuario) {
        if (cantidad == null || cantidad.signum() <= 0) {
            throw new BadRequestException("La cantidad debe ser mayor a 0");
        }
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate hoy = ahora.toLocalDate();

        Empresa empresa = empresaRepository.findByIdParaCodigo(insumo.getEmpresa().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa no encontrada"));

        Lote lote = loteRepository.save(Lote.builder()
                .codigo(empresa.siguienteCodigoLote())
                .insumo(insumo)
                .empresa(empresa)
                .cantidadInicial(cantidad)
                .cantidadRestante(cantidad)
                .fechaVencimiento(fechaVencimiento)
                .fechaRegistro(fechaRegistro == null ? hoy : fechaRegistro)
                .costoTotal(costoTotal)
                .estado(EstadoLote.VIGENTE)
                .build());
        empresaRepository.save(empresa);

        movimientoService.registrarCompra(lote, usuario, ahora);
        historialService.registrarCreacion(TipoEntidad.LOTE, lote.getId(), lote.getCodigo(),
                empresa, usuario, "%s · %s".formatted(insumo.getNombre(),
                        cantidad.stripTrailingZeros().toPlainString()));

        // Reponer stock puede cerrar la alerta de "stock bajo" del insumo.
        alertaService.resolverStockBajoSiRepuesto(insumo, stockService.stockDe(insumo), ahora);

        // Si la compra entra ya dentro de la ventana de aviso, avisa de una vez.
        int diasAviso = stockService.configuracionDe(empresa.getId()).getDiasAvisoVencimiento();
        alertaService.reevaluarPorCambioDeFecha(lote, diasAviso, hoy, ahora);

        return lote;
    }

    /**
     * Editar un lote (E7 #1): cantidad, fecha de vencimiento o costo.
     *
     * <p>Cambiar la cantidad deja un ajuste además de la fila de historial, y
     * cambiar la fecha reevalúa las alertas del lote (D21) — incluido el caso
     * de un lote que figuraba vencido por un error de tipeo y vuelve a contar
     * como stock.
     */
    @Transactional
    public Lote editar(Long id, BigDecimal nuevaCantidad, LocalDate nuevaFecha,
                       BigDecimal nuevoCosto, Usuario usuario) {
        Lote lote = obtener(id, usuario.getEmpresa().getId());
        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDate hoy = ahora.toLocalDate();

        HistorialService.Edicion edicion = historialService.edicionDe(
                TipoEntidad.LOTE, lote.getId(), lote.getCodigo(), lote.getEmpresa(), usuario);

        LocalDate fechaAnterior = lote.getFechaVencimiento();
        boolean cambiaFecha = nuevaFecha != null && !nuevaFecha.equals(fechaAnterior);

        if (nuevoCosto != null) {
            edicion.campo("Costo total", lote.getCostoTotal(), nuevoCosto);
            lote.setCostoTotal(nuevoCosto);
        }

        if (cambiaFecha) {
            edicion.campo("Fecha de vencimiento", fechaAnterior, nuevaFecha);
            lote.setFechaVencimiento(nuevaFecha);

            // La fecha estaba mal tecleada y el lote figuraba vencido: vuelve a
            // contar como stock en vez de quedar enterrado para siempre.
            if (lote.getEstado() == EstadoLote.VENCIDO && !nuevaFecha.isBefore(hoy)) {
                lote.reabrir();
            }
        }

        if (nuevaCantidad != null && nuevaCantidad.compareTo(lote.getCantidadRestante()) != 0) {
            if (nuevaCantidad.signum() < 0) {
                throw new BadRequestException("La cantidad no puede ser negativa");
            }
            edicion.campo("Cantidad", lote.getCantidadRestante(), nuevaCantidad);
            movimientoService.registrarAjuste(lote, lote.getCantidadRestante(), nuevaCantidad,
                    usuario, ahora);
        }

        edicion.guardar();
        loteRepository.save(lote);

        if (cambiaFecha) {
            int diasAviso = stockService.configuracionDe(lote.getEmpresa().getId())
                    .getDiasAvisoVencimiento();
            alertaService.reevaluarPorCambioDeFecha(lote, diasAviso, hoy, ahora);
        }

        return lote;
    }

    /**
     * Pasa a VENCIDO los lotes que ya cumplieron fecha y congela lo que se
     * perdió (D30). La F3 llamará a esto desde el job de las 00:05 y al
     * arrancar la aplicación (D18); la lógica vive aquí para poder probarla
     * sin depender del planificador.
     *
     * <p>El stock no espera a esto: la consulta agregada ya descarta los lotes
     * pasados de fecha aunque sigan marcados vigentes. Este proceso es el que
     * deja constancia de la pérdida y mueve las alertas.
     */
    @Transactional
    public int cerrarVencidos(LocalDate hoy) {
        LocalDateTime ahora = LocalDateTime.now(clock);
        List<Lote> vencidos = loteRepository.vencidosSinCerrar(hoy);

        for (Lote lote : vencidos) {
            alertaService.expirarAlertasDeLote(lote, ahora);
            lote.cerrar(EstadoLote.VENCIDO, ahora);
            loteRepository.save(lote);
            alertaService.crearVencido(lote, hoy);
        }
        return vencidos.size();
    }

    @Transactional
    public void eliminar(Long id, Usuario usuario) {
        Lote lote = obtener(id, usuario.getEmpresa().getId());
        // Solo se puede borrar un lote que no se haya tocado: su propia COMPRA
        // no cuenta, cualquier otro movimiento si.
        if (movimientoRepository.existsByLoteIdAndTipoNot(lote.getId(), TipoMovimiento.COMPRA)) {
            throw new ConflictException(
                    "No se puede eliminar el lote %s porque ya tiene usos registrados"
                            .formatted(lote.codigoVisible()));
        }
        historialService.registrarEliminacion(TipoEntidad.LOTE, lote.getId(), lote.getCodigo(),
                lote.getEmpresa(), usuario, lote.getInsumo().getNombre());
        loteRepository.delete(lote);
    }

    @Transactional(readOnly = true)
    public Lote obtener(Long id, Long empresaId) {
        return loteRepository.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Lote con id=" + id + " no encontrado en su empresa"));
    }

    /** Los que vencen primero, para la lista de Inicio. */
    @Transactional(readOnly = true)
    public List<Lote> porVencer(Long empresaId, int limite) {
        return loteRepository.porVencer(empresaId).stream().limit(limite).toList();
    }

    /** El vencimiento mas cercano de cada insumo, para la tabla de Stock. */
    @Transactional(readOnly = true)
    public java.util.Map<Long, LocalDate> proximoVencimientoPorInsumo(Long empresaId) {
        java.util.Map<Long, LocalDate> proximos = new java.util.HashMap<>();
        // porVencer() ya viene ordenado por fecha ascendente: el primero de cada
        // insumo es el que vence antes.
        for (Lote lote : loteRepository.porVencer(empresaId)) {
            proximos.putIfAbsent(lote.getInsumo().getId(), lote.getFechaVencimiento());
        }
        return proximos;
    }

    @Transactional(readOnly = true)
    public String etiquetaDe(Lote lote) {
        return FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), LocalDate.now(clock));
    }
}
