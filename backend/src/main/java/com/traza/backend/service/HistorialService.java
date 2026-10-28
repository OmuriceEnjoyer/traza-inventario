package com.traza.backend.service;

import com.traza.backend.entity.*;
import com.traza.backend.repository.CambioRegistroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Historial de modificaciones (E7 #3).
 *
 * <p>Graba una fila <strong>por campo que realmente cambió</strong>, no una por
 * operación: así la pantalla muestra "Fecha de vencimiento: 30/10 → 30/11" en
 * vez de un volcado. Un campo que se "edita" con el mismo valor no deja rastro.
 */
@Service
@RequiredArgsConstructor
public class HistorialService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CambioRegistroRepository cambioRepository;
    private final Clock clock;

    /**
     * Acumula los campos que cambian durante una edición y los graba de golpe.
     * Se usa así: se abre uno, se le pasa cada campo con su valor viejo y
     * nuevo, y al final {@link Edicion#guardar()}.
     */
    public Edicion edicionDe(TipoEntidad tipoEntidad, Long entidadId, String codigo,
                             Empresa empresa, Usuario usuario) {
        return new Edicion(tipoEntidad, entidadId, codigo, empresa, usuario);
    }

    @Transactional
    public void registrarCreacion(TipoEntidad tipoEntidad, Long entidadId, String codigo,
                                  Empresa empresa, Usuario usuario, String descripcion) {
        cambioRepository.save(CambioRegistro.builder()
                .empresa(empresa)
                .tipoEntidad(tipoEntidad)
                .entidadId(entidadId)
                .entidadCodigo(codigo)
                .tipoCambio(TipoCambio.CREACION)
                .campo("Creación")
                .valorAnterior(null)
                .valorNuevo(descripcion)
                .usuario(usuario)
                .fecha(LocalDateTime.now(clock))
                .build());
    }

    @Transactional
    public void registrarEliminacion(TipoEntidad tipoEntidad, Long entidadId, String codigo,
                                     Empresa empresa, Usuario usuario, String descripcion) {
        cambioRepository.save(CambioRegistro.builder()
                .empresa(empresa)
                .tipoEntidad(tipoEntidad)
                .entidadId(entidadId)
                .entidadCodigo(codigo)
                .tipoCambio(TipoCambio.ELIMINACION)
                .campo("Eliminación")
                .valorAnterior(descripcion)
                .valorNuevo(null)
                .usuario(usuario)
                .fecha(LocalDateTime.now(clock))
                .build());
    }

    @Transactional(readOnly = true)
    public List<CambioRegistro> historialDe(Long empresaId, TipoEntidad tipoEntidad, Long entidadId) {
        return cambioRepository.findByEmpresaIdAndTipoEntidadAndEntidadIdOrderByFechaDesc(
                empresaId, tipoEntidad, entidadId);
    }

    /**
     * El historial que se ve al abrir un insumo: lo suyo y lo de sus lotes,
     * mezclado por fecha.
     *
     * <p>Sin los lotes la pantalla se quedaba casi siempre vacia: lo que la
     * gente corrige (E7 #1) es la cantidad y la fecha de un lote, no el
     * insumo.
     */
    @Transactional(readOnly = true)
    public List<CambioRegistro> historialDeInsumoConSusLotes(Long empresaId, Long insumoId,
                                                             Collection<Long> loteIds) {
        List<CambioRegistro> cambios = new ArrayList<>(
                historialDe(empresaId, TipoEntidad.INSUMO, insumoId));
        if (!loteIds.isEmpty()) {
            cambios.addAll(cambioRepository
                    .findByEmpresaIdAndTipoEntidadAndEntidadIdInOrderByFechaDesc(
                            empresaId, TipoEntidad.LOTE, loteIds));
        }
        cambios.sort(Comparator.comparing(CambioRegistro::getFecha).reversed());
        return cambios;
    }

    @Transactional(readOnly = true)
    public List<CambioRegistro> historialDeEmpresa(Long empresaId) {
        return cambioRepository.findByEmpresaIdOrderByFechaDesc(empresaId);
    }

    /**
     * Vista general del dueño, con los filtros de la pantalla. Se filtra en
     * memoria a proposito: un restaurante pequeño tiene cientos de filas de
     * historial, no millones, y asi no hay cuatro consultas casi iguales.
     */
    @Transactional(readOnly = true)
    public List<CambioRegistro> buscar(Long empresaId, TipoEntidad tipoEntidad, Long entidadId,
                                       LocalDate desde, LocalDate hasta) {
        return cambioRepository.findByEmpresaIdOrderByFechaDesc(empresaId).stream()
                .filter(c -> tipoEntidad == null || c.getTipoEntidad() == tipoEntidad)
                .filter(c -> entidadId == null || entidadId.equals(c.getEntidadId()))
                .filter(c -> desde == null || !c.getFecha().toLocalDate().isBefore(desde))
                .filter(c -> hasta == null || !c.getFecha().toLocalDate().isAfter(hasta))
                .toList();
    }

    // --- formateo de valores para mostrar ----------------------------------

    public static String formatear(Object valor) {
        if (valor == null) {
            return null;
        }
        if (valor instanceof LocalDate fecha) {
            return fecha.format(FECHA);
        }
        if (valor instanceof java.math.BigDecimal numero) {
            return numero.stripTrailingZeros().toPlainString();
        }
        return valor.toString();
    }

    /** Una edición en curso: junta los campos que cambiaron y los graba al final. */
    public class Edicion {

        private final TipoEntidad tipoEntidad;
        private final Long entidadId;
        private final String codigo;
        private final Empresa empresa;
        private final Usuario usuario;
        private final List<CambioRegistro> cambios = new ArrayList<>();

        private Edicion(TipoEntidad tipoEntidad, Long entidadId, String codigo,
                        Empresa empresa, Usuario usuario) {
            this.tipoEntidad = tipoEntidad;
            this.entidadId = entidadId;
            this.codigo = codigo;
            this.empresa = empresa;
            this.usuario = usuario;
        }

        /** Apunta el campo solo si el valor cambió de verdad. */
        public Edicion campo(String nombre, Object anterior, Object nuevo) {
            String viejo = formatear(anterior);
            String actual = formatear(nuevo);
            if (Objects.equals(viejo, actual)) {
                return this;
            }
            cambios.add(CambioRegistro.builder()
                    .empresa(empresa)
                    .tipoEntidad(tipoEntidad)
                    .entidadId(entidadId)
                    .entidadCodigo(codigo)
                    .tipoCambio(TipoCambio.EDICION)
                    .campo(nombre)
                    .valorAnterior(viejo)
                    .valorNuevo(actual)
                    .usuario(usuario)
                    .fecha(LocalDateTime.now(clock))
                    .build());
            return this;
        }

        public boolean huboCambios() {
            return !cambios.isEmpty();
        }

        public void guardar() {
            if (!cambios.isEmpty()) {
                cambioRepository.saveAll(cambios);
            }
        }
    }
}
