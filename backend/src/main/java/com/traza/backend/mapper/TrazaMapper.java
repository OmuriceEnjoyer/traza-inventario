package com.traza.backend.mapper;

import com.traza.backend.domain.FechasUtil;
import com.traza.backend.domain.StockCalculator;
import com.traza.backend.dto.alerta.AlertaResponseDTO;
import com.traza.backend.dto.historial.CambioResponseDTO;
import com.traza.backend.dto.insumo.InsumoFrecuenteDTO;
import com.traza.backend.dto.insumo.InsumoResponseDTO;
import com.traza.backend.dto.lote.LoteResponseDTO;
import com.traza.backend.dto.movimiento.MovimientoResponseDTO;
import com.traza.backend.dto.usuario.UsuarioResponseDTO;
import com.traza.backend.entity.*;
import com.traza.backend.service.InsumoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * De entidades a DTOs.
 *
 * <p>Aquí se calculan los derivados que no son columnas —estado de stock, nivel,
 * días para vencer, etiquetas— para que ningún controlador los repita y para
 * que las palabras que ve el usuario salgan de un solo sitio.
 */
@Component
@RequiredArgsConstructor
public class TrazaMapper {

    private final Clock clock;

    private LocalDate hoy() {
        return LocalDate.now(clock);
    }

    // --- insumo -------------------------------------------------------------

    public InsumoResponseDTO aInsumo(Insumo insumo, BigDecimal stock,
                                     ConfiguracionAlertaEmpresa config,
                                     LocalDate proximoVencimiento) {
        EstadoStock estado = StockCalculator.calcularEstado(
                stock, insumo.getMinimo(), config.getUmbralStockBajo(), config.getUmbralQuedaPoco());

        return InsumoResponseDTO.builder()
                .id(insumo.getId())
                .codigo(insumo.getCodigo())
                .nombre(insumo.getNombre())
                .unidad(insumo.getUnidad())
                .hayEtiqueta(cantidadConUnidad(stock, insumo.getUnidad()))
                .minimoEtiqueta(cantidadConUnidad(insumo.getMinimo(), insumo.getUnidad()))
                .minimo(insumo.getMinimo())
                .stockActual(stock)
                .estadoStock(estado)
                .estadoEtiqueta(etiquetaDe(estado, stock))
                .nivelPct(StockCalculator.nivelPct(stock, insumo.getMinimo()))
                .bajoElMinimo(StockCalculator.estaBajoElMinimo(stock, insumo.getMinimo()))
                .proximoVencimiento(proximoVencimiento)
                .costoUnitarioReferencia(insumo.getCostoUnitarioReferencia())
                .activo(insumo.isActivo())
                .build();
    }

    /**
     * "5 baldes", "1 balde", "2.5 kg". La pluralizacion vive aqui y no en el
     * frontend: la sabe el enum Unidad y no tiene por que repetirse.
     */
    public static String cantidadConUnidad(BigDecimal cantidad, Unidad unidad) {
        if (cantidad == null) {
            return null;
        }
        return "%s %s".formatted(
                cantidad.stripTrailingZeros().toPlainString(), unidad.etiqueta(cantidad));
    }

    /** Color y palabra, siempre juntos (regla 2 de CLAUDE.md). */
    public static String etiquetaDe(EstadoStock estado) {
        return switch (estado) {
            case BIEN -> "Bien";
            case QUEDA_POCO -> "Queda poco";
            case STOCK_BAJO -> "Stock bajo";
        };
    }

    /**
     * Lo mismo, pero distinguiendo el cero: "stock bajo" y "no queda nada" son
     * dos situaciones distintas en una cocina, y la segunda no admite esperar.
     * El color es el mismo rojo, asi que el estado no cambia: cambia la palabra.
     */
    public static String etiquetaDe(EstadoStock estado, BigDecimal stock) {
        boolean vacio = stock == null || stock.signum() <= 0;
        return estado == EstadoStock.STOCK_BAJO && vacio ? "Agotado" : etiquetaDe(estado);
    }

    public InsumoFrecuenteDTO aFrecuente(InsumoService.Frecuente frecuente) {
        Insumo insumo = frecuente.insumo();
        return InsumoFrecuenteDTO.builder()
                .id(insumo.getId())
                .codigo(insumo.getCodigo())
                .nombre(insumo.getNombre())
                .unidad(insumo.getUnidad())
                .cantidadesFrecuentes(aCantidades(frecuente.cantidadesFrecuentes(), insumo.getUnidad()))
                .cantidadesUsoFrecuentes(
                        aCantidades(frecuente.cantidadesUsoFrecuentes(), insumo.getUnidad()))
                .build();
    }

    /** Los botones de cantidad, ya con su texto: "1 balde", "5 baldes". */
    private static List<InsumoFrecuenteDTO.CantidadDTO> aCantidades(List<BigDecimal> cantidades,
                                                                    Unidad unidad) {
        return cantidades.stream()
                .map(c -> InsumoFrecuenteDTO.CantidadDTO.builder()
                        .valor(c)
                        .etiqueta(cantidadConUnidad(c, unidad))
                        .build())
                .toList();
    }

    // --- lote ---------------------------------------------------------------

    public LoteResponseDTO aLote(Lote lote, int diasAviso) {
        LocalDate hoy = hoy();
        return LoteResponseDTO.builder()
                .id(lote.getId())
                .codigo(lote.getCodigo())
                .insumoId(lote.getInsumo().getId())
                .insumoNombre(lote.getInsumo().getNombre())
                .unidad(lote.getInsumo().getUnidad())
                .cantidadInicial(lote.getCantidadInicial())
                .cantidadRestante(lote.getCantidadRestante())
                .cantidadEtiqueta(cantidadConUnidad(
                        lote.getCantidadRestante(), lote.getInsumo().getUnidad()))
                .fechaVencimiento(lote.getFechaVencimiento())
                .fechaRegistro(lote.getFechaRegistro())
                .diasParaVencer(FechasUtil.diasParaVencer(lote.getFechaVencimiento(), hoy))
                .etiqueta(FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), hoy))
                .nivel(FechasUtil.nivelVencimiento(lote.getFechaVencimiento(), hoy, diasAviso).name())
                .estado(lote.getEstado())
                .costoTotal(lote.getCostoTotal())
                .build();
    }

    public List<LoteResponseDTO> aLotes(List<Lote> lotes, int diasAviso) {
        return lotes.stream().map(l -> aLote(l, diasAviso)).toList();
    }

    // --- movimiento ---------------------------------------------------------

    public MovimientoResponseDTO aMovimiento(Movimiento movimiento) {
        return MovimientoResponseDTO.builder()
                .id(movimiento.getId())
                .tipo(movimiento.getTipo())
                .tipoEtiqueta(movimiento.getTipo().getEtiqueta())
                .esEntrada(movimiento.getTipo().esEntrada())
                .insumoId(movimiento.getInsumo().getId())
                .insumoNombre(movimiento.getInsumo().getNombre())
                .unidad(movimiento.getInsumo().getUnidad())
                .loteId(movimiento.getLote() == null ? null : movimiento.getLote().getId())
                .loteCodigo(movimiento.getLote() == null ? null : movimiento.getLote().getCodigo())
                .cantidad(movimiento.getCantidad())
                .cantidadEtiqueta("%s %s".formatted(
                        movimiento.getTipo().esEntrada() ? "+" : "−",
                        cantidadConUnidad(movimiento.getCantidad(),
                                movimiento.getInsumo().getUnidad())))
                .valorizado(movimiento.getValorizado())
                .usuario(movimiento.getUsuario() == null ? null : movimiento.getUsuario().getUsername())
                .alertaOrigenId(movimiento.getAlertaOrigen() == null
                        ? null : movimiento.getAlertaOrigen().getId())
                .fecha(movimiento.getFecha())
                .nota(movimiento.getNota())
                .build();
    }

    public List<MovimientoResponseDTO> aMovimientos(List<Movimiento> movimientos) {
        return movimientos.stream().map(this::aMovimiento).toList();
    }

    // --- alerta -------------------------------------------------------------

    public AlertaResponseDTO aAlerta(Alerta alerta, int diasAviso) {
        LocalDate hoy = hoy();
        Lote lote = alerta.getLote();

        return AlertaResponseDTO.builder()
                .id(alerta.getId())
                .tipo(alerta.getTipo())
                .estado(alerta.getEstado())
                .mensaje(mensajeAlDia(alerta, lote, hoy))
                .leida(alerta.isLeida())
                .insumoId(alerta.getInsumo().getId())
                .insumoNombre(alerta.getInsumo().getNombre())
                .loteId(lote == null ? null : lote.getId())
                .loteCodigo(lote == null ? null : lote.getCodigo())
                .cantidad(lote == null ? null : lote.getCantidadRestante())
                .unidad(alerta.getInsumo().getUnidad().name())
                .fechaVencimiento(lote == null ? null : lote.getFechaVencimiento())
                .etiqueta(lote == null
                        ? null : FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), hoy))
                .nivel(lote == null
                        ? null : FechasUtil.nivelVencimiento(lote.getFechaVencimiento(), hoy, diasAviso).name())
                .createdAt(alerta.getCreatedAt())
                .fechaResolucion(alerta.getFechaResolucion())
                .acciones(accionesDe(alerta))
                .build();
    }

    /**
     * El mensaje de una alerta de vencimiento, recalculado con el dia de hoy y
     * con lo que queda del lote.
     *
     * <p>El texto guardado se congela cuando la alerta nace: al dia siguiente
     * la tarjeta decia "En 6 dias" y debajo, calculada al vuelo, "En 5 dias".
     * Y si el lote se uso a medias, la cantidad tampoco era la de ahora. Lo
     * guardado se queda para el historial; lo que se lee en pantalla sale de
     * los datos de hoy.
     *
     * <p>Las de stock bajo no tienen lote y su numero sale del stock, que el
     * mapper no tiene a mano: se quedan con su texto. Mientras la alerta siga
     * activa el insumo sigue bajo el minimo, asi que lo que dice es cierto
     * aunque la cifra se haya movido.
     */
    private static String mensajeAlDia(Alerta alerta, Lote lote, LocalDate hoy) {
        if (lote == null || lote.getFechaVencimiento() == null) {
            return alerta.getMensaje();
        }
        String cola = alerta.getTipo() == TipoAlerta.VENCIDO
                ? "ya no cuenta como stock"
                : "úsala primero";
        return "%s: %s · %s · %s".formatted(
                FechasUtil.etiquetaVencimiento(lote.getFechaVencimiento(), hoy),
                alerta.getInsumo().getNombre(),
                cantidadConUnidad(lote.getCantidadRestante(), alerta.getInsumo().getUnidad()),
                cola);
    }

    /**
     * Los botones de la tarjeta. "Agregar a compras" solo navega a la sección
     * Compras (D20, D22): la lista se deriva sola de estar bajo el mínimo, así
     * que no hay nada que marcar.
     */
    private static List<String> accionesDe(Alerta alerta) {
        if (!alerta.estaActiva()) {
            return List.of();
        }
        List<String> acciones = new ArrayList<>();
        if (alerta.getTipo() == TipoAlerta.STOCK_BAJO) {
            acciones.add("AGREGAR_A_COMPRAS");
        } else {
            acciones.add("YA_LA_USE");
            acciones.add("SE_MALOGRO");
        }
        return acciones;
    }

    // --- usuario e historial -------------------------------------------------

    public UsuarioResponseDTO aUsuario(Usuario usuario) {
        return UsuarioResponseDTO.builder()
                .id(usuario.getId())
                .username(usuario.getUsername())
                .nombre("%s %s".formatted(usuario.getFirstName(), usuario.getLastName()).trim())
                .email(usuario.getEmail())
                .role(usuario.getRole())
                .rolEtiqueta(usuario.getRole().etiqueta())
                .enabled(usuario.isEnabled())
                .build();
    }

    /**
     * Como suena el campo dentro de una frase. Sin esto la pantalla decia
     * "Corrigio Fecha de vencimiento", que no lo escribiria nadie.
     */
    private static final Map<String, String> CAMPOS = Map.of(
            "Nombre", "el nombre",
            "Unidad", "la unidad",
            "Mínimo", "el mínimo",
            "Costo de referencia", "el costo de referencia",
            "Costo total", "el costo",
            "Fecha de vencimiento", "la fecha de vencimiento",
            "Cantidad", "la cantidad");

    /**
     * El historial en español, no en nombres de campo: antes salia
     * "Creó Creación: Salsa de ají · 5" porque la pantalla pegaba el tipo de
     * cambio con el nombre del campo (E7 #3).
     */
    private static String resumenDe(CambioRegistro cambio) {
        boolean esLote = cambio.getTipoEntidad() == TipoEntidad.LOTE;
        return switch (cambio.getTipoCambio()) {
            case CREACION -> esLote
                    ? "Registró la compra: " + cambio.getValorNuevo()
                    : "Creó el insumo: " + cambio.getValorNuevo();
            case ELIMINACION -> esLote
                    ? "Eliminó la compra: " + cambio.getValorAnterior()
                    : "Eliminó el insumo: " + cambio.getValorAnterior();
            case EDICION -> "Corrigió %s: %s → %s".formatted(
                    CAMPOS.getOrDefault(cambio.getCampo(),
                            cambio.getCampo() == null ? "un dato" : cambio.getCampo().toLowerCase()),
                    valorOGuion(cambio.getValorAnterior()),
                    valorOGuion(cambio.getValorNuevo()));
        };
    }

    private static String valorOGuion(String valor) {
        return valor == null || valor.isBlank() ? "—" : valor;
    }

    public CambioResponseDTO aCambio(CambioRegistro cambio) {
        return CambioResponseDTO.builder()
                .id(cambio.getId())
                .fecha(cambio.getFecha())
                .usuario(cambio.getUsuario() == null ? null : cambio.getUsuario().getUsername())
                .tipoEntidad(cambio.getTipoEntidad())
                .entidadId(cambio.getEntidadId())
                .entidadCodigo(cambio.getEntidadCodigo())
                .tipoCambio(cambio.getTipoCambio())
                .campo(cambio.getCampo())
                .resumen(resumenDe(cambio))
                .valorAnterior(cambio.getValorAnterior())
                .valorNuevo(cambio.getValorNuevo())
                .build();
    }
}
