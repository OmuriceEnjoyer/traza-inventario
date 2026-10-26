package com.traza.backend.service;

import com.traza.backend.entity.*;
import com.traza.backend.exception.BadRequestException;
import com.traza.backend.exception.ConflictException;
import com.traza.backend.exception.ResourceNotFoundException;
import com.traza.backend.repository.EmpresaRepository;
import com.traza.backend.repository.InsumoRepository;
import com.traza.backend.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InsumoService {

    private final InsumoRepository insumoRepository;
    private final LoteRepository loteRepository;
    private final EmpresaRepository empresaRepository;
    private final HistorialService historialService;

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
        return insumoRepository.save(insumo);
    }

    /**
     * Baja lógica (D12): un borrado real rompería el historial y las cifras de
     * Compras, que mencionan insumos pasados.
     */
    @Transactional
    public void desactivar(Long id, Usuario usuario) {
        Insumo insumo = obtener(id, usuario.getEmpresa().getId());

        boolean tieneLotesVigentes = loteRepository
                .findByInsumoIdAndEstadoOrderByFechaVencimientoAsc(insumo.getId(), EstadoLote.VIGENTE)
                .stream()
                .anyMatch(l -> l.getCantidadRestante().signum() > 0);

        if (tieneLotesVigentes) {
            throw new ConflictException(
                    "No se puede eliminar '%s' porque todavía tiene lotes con cantidad"
                            .formatted(insumo.getNombre()));
        }

        insumo.setActivo(false);
        insumoRepository.save(insumo);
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
}
