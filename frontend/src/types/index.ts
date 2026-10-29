/**
 * Lo que devuelve la API, campo por campo.
 *
 * Las cantidades son `number`: un `BigDecimal` de Java viaja como número JSON
 * (`"minimo": 3.000`), no como texto. En la F4a estos campos se declararon
 * `string` y no se notó porque las pantallas solo pintan las etiquetas; al
 * mandar cantidades de vuelta en la F4b el tipo tenía que dejar de mentir.
 *
 * Aun así **no se hace aritmética con ellas**: eso ya lo resolvió el backend.
 * Para enseñarlas al usuario está siempre la versión ya pluralizada
 * (`hayEtiqueta`, `cantidadEtiqueta`…); el número solo sirve para volver a
 * mandarlo y para rellenar un campo editable.
 */

/** Los 3 colores de la tabla Stock (D1). La palabra la manda la API. */
export type EstadoStock = 'BIEN' | 'QUEDA_POCO' | 'STOCK_BAJO';

/** Urgencia de un vencimiento, tal como la calcula el backend. */
export type Nivel = 'ROJO' | 'AMBAR' | 'VERDE' | 'NEUTRO';

export type EstadoLote = 'VIGENTE' | 'AGOTADO' | 'VENCIDO' | 'MERMADO';

export type Unidad =
  | 'KG' | 'GRAMO' | 'LITRO' | 'MILILITRO' | 'UNIDAD' | 'BALDE'
  | 'BIDON' | 'SACO' | 'CAJA' | 'PAQUETE' | 'DOCENA' | 'LATA'
  | 'BOTELLA' | 'BOLSA' | 'JABA' | 'ATADO';

/** Los dos roles de un restaurante. El encargado no ve montos en soles (D27). */
export type Rol = 'DUENO' | 'ENCARGADO';

export interface AuthUser {
  userId: number;
  role: Rol;
  empresaId: number;
  username: string;
}

export interface RegisterData {
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  empresaNombre: string;
}

/** Una fila de la tabla Stock. El estado y el nivel los calcula el backend. */
export interface Insumo {
  id: number;
  codigo: string;
  nombre: string;
  unidad: Unidad;
  minimo: number;
  minimoEtiqueta: string;
  stockActual: number;
  hayEtiqueta: string;
  estadoStock: EstadoStock;
  estadoEtiqueta: string;
  nivelPct: number;
  /** Concepto aparte del color (D1): manda en la lista de compras y en "Por comprar". */
  bajoElMinimo: boolean;
  proximoVencimiento: string | null;
  costoUnitarioReferencia: number;
  activo: boolean;
}

/** Una compra concreta. `etiqueta` ya viene como "Vence mañana" o "En 4 días". */
export interface Lote {
  id: number;
  codigo: string;
  insumoId: number;
  insumoNombre: string;
  unidad: Unidad;
  cantidadInicial: number;
  cantidadRestante: number;
  cantidadEtiqueta: string;
  fechaVencimiento: string | null;
  fechaRegistro: string;
  diasParaVencer: number | null;
  etiqueta: string;
  nivel: Nivel;
  estado: EstadoLote;
  costoTotal: number | null;
}

/** Los 3 contadores cuentan insumos, no lotes (D5). */
export interface Inicio {
  fecha: string;
  vencenEstaSemana: number;
  porComprar: number;
  /** De los "por comprar", los que están en cero (D41). */
  agotados: number;
  todoBien: number;
  vencePrimero: Lote[];
  totalPorVencer: number;
}

export interface Movimiento {
  id: number;
  tipo: 'COMPRA' | 'USO' | 'MERMA' | 'AJUSTE_ENTRADA' | 'AJUSTE_SALIDA';
  /** "Compra", "Uso", "Se malogró". */
  tipoEtiqueta: string;
  esEntrada: boolean;
  insumoId: number;
  insumoNombre: string;
  unidad: Unidad;
  loteId: number | null;
  loteCodigo: string | null;
  cantidad: number;
  /** Ya pluralizada y con signo: "+ 5 baldes". */
  cantidadEtiqueta: string;
  valorizado: number;
  usuario: string | null;
  alertaOrigenId: number | null;
  fecha: string;
  nota: string | null;
}

/** Un uso puede repartirse entre varios lotes (FEFO), de ahí la lista. */
export interface ResultadoUso {
  movimientos: Movimiento[];
  stockResultante: number;
  estadoResultante: EstadoStock;
}

// --- pantalla de 3 toques ---------------------------------------------------

/** Un botón de cantidad: el número que se manda y el texto que se lee. */
export interface CantidadFrecuente {
  valor: number;
  etiqueta: string;
}

/**
 * Un insumo de la columna 1, con sus cantidades. Las de compra y las de uso son
 * distintas a propósito (D32): se compra de cinco en cinco y se usa de uno en
 * uno.
 */
export interface InsumoFrecuente {
  id: number;
  codigo: string;
  nombre: string;
  unidad: Unidad;
  cantidadesFrecuentes: CantidadFrecuente[];
  cantidadesUsoFrecuentes: CantidadFrecuente[];
}

/** Una de las 16 unidades con su texto, para el formulario de "Otro…" (D6). */
export interface UnidadInfo {
  valor: Unidad;
  singular: string;
  plural: string;
  /** Lo que se ofrece en "¿Cuánto?" mientras el insumo no tiene historia (D38). */
  cantidadesSugeridas: number[];
}

export interface NuevoInsumo {
  nombre: string;
  unidad: Unidad;
  minimo: number;
  /** Obligatorio y mayor que 0 (D16): sin él las cifras en soles salen en 0. */
  costoUnitarioReferencia: number;
}

export interface NuevoLote {
  /** Uno de los dos: el insumo que ya existe... */
  insumoId?: number;
  /** ...o uno que se crea con la compra, en la misma transacción (D39). */
  insumoNuevo?: NuevoInsumo;
  cantidad: number;
  /** Nula en los no perecibles. */
  fechaVencimiento?: string | null;
  costoTotal?: number | null;
}

// --- alertas ----------------------------------------------------------------

export type TipoAlerta = 'VENCE_PRONTO' | 'VENCIDO' | 'STOCK_BAJO';

export type EstadoAlerta =
  | 'ACTIVA' | 'RESUELTA_USADA' | 'RESUELTA_MERMA'
  | 'RESUELTA_REPUESTA' | 'DESCARTADA' | 'EXPIRADA';

/** Los botones de la tarjeta. "Agregar a compras" solo navega (D20). */
export type AccionAlerta = 'YA_LA_USE' | 'SE_MALOGRO' | 'AGREGAR_A_COMPRAS';

export interface Alerta {
  id: number;
  tipo: TipoAlerta;
  estado: EstadoAlerta;
  /** El texto completo, ya armado por la API. */
  mensaje: string;
  leida: boolean;
  insumoId: number;
  insumoNombre: string;
  loteId: number | null;
  loteCodigo: string | null;
  cantidad: number | null;
  unidad: Unidad;
  fechaVencimiento: string | null;
  /** "Vence mañana", "En 4 días". Nula en las de stock bajo. */
  etiqueta: string | null;
  nivel: Nivel | null;
  createdAt: string;
  fechaResolucion: string | null;
  acciones: AccionAlerta[];
}

/**
 * `movimientoCreado: false` no es un error: el lote ya estaba cerrado y esa
 * pérdida se contabilizó al vencer (D30). Solo se cerró la alerta.
 */
export interface ResultadoAccion {
  alerta: Alerta;
  movimiento: Movimiento | null;
  movimientoCreado: boolean;
}

export interface ConfiguracionAlerta {
  avisoEnApp: boolean;
  /** La hora del resumen diario, no la de generación de alertas (D18). */
  horaResumenDiario: string;
  correoResumen: string | null;
  umbralStockBajo: number;
  umbralQuedaPoco: number;
  diasAvisoVencimiento: number;
}

// --- compras ----------------------------------------------------------------

/** Una línea de "Qué comprar para volver a tu mínimo" (§4.1). */
export interface ItemCompra {
  insumoId: number;
  codigo: string;
  nombre: string;
  unidad: Unidad;
  hay: number;
  hayEtiqueta: string;
  minimo: number;
  minimoEtiqueta: string;
  comprar: number;
  /** "Comprar 12 kg". */
  comprarEtiqueta: string;
  /** false si el insumo nunca ha tenido un lote con fecha: se preselecciona "No vence". */
  usaVencimiento: boolean;
  diasCobertura: number | null;
  /** "te alcanza para 2 días"; nula si aún no hay datos de consumo. */
  etiquetaCobertura: string | null;
}

/** "Cuánto te dura" (§4.2, D23). Sin datos los números van en null. */
export interface Cobertura {
  insumoId: number;
  codigo: string;
  nombre: string;
  unidad: Unidad;
  stock: number;
  stockEtiqueta: string;
  consumoDiario: number | null;
  consumoEtiqueta: string | null;
  diasCobertura: number | null;
  minimoCubreDias: number | null;
  minimoCubreEtiqueta: string | null;
  hayDatos: boolean;
  etiqueta: string;
  nivel: Nivel;
}

/** "Qué estás comprando de más" (§4.3, D24). */
export interface Sobrecompra {
  insumoId: number;
  codigo: string;
  nombre: string;
  unidad: Unidad;
  lotesPerdidos: number;
  lotesCerrados: number;
  cantidadPerdida: number;
  resumenEtiqueta: string;
  compraTipica: number | null;
  compraSugerida: number | null;
  sugerenciaEtiqueta: string;
}

/**
 * Una pérdida concreta, no un lote: con D30 el mismo lote puede salir dos veces
 * (mermado a medias el lunes y vencido el jueves), así que la clave es `id`.
 */
export interface ItemBotado {
  id: number;
  fecha: string;
  /** "lun 26 oct". */
  fechaEtiqueta: string;
  loteId: number | null;
  loteCodigo: string;
  insumoNombre: string;
  cantidad: number;
  cantidadEtiqueta: string;
  unidad: Unidad;
  motivo: string;
}

/** `total` llega null para el encargado (D27). Sin pérdidas es 0, no null. */
export interface Botado {
  desde: string;
  hasta: string;
  total: number | null;
  semanaAnterior: number | null;
  items: ItemBotado[];
}

export interface ResumenCompras {
  cobertura: Cobertura[];
  compraDeMas: Sobrecompra[];
  botado: Botado;
}

export interface ItemComprado {
  insumoId: number;
  cantidad: number;
  fechaVencimiento?: string | null;
  costoTotal?: number | null;
}

// --- detalle de insumo ------------------------------------------------------

export interface InsumoDetalle {
  insumo: Insumo;
  lotes: Lote[];
  ultimosMovimientos: Movimiento[];
}

export type TipoCambio = 'CREACION' | 'EDICION' | 'ELIMINACION';
export type TipoEntidad = 'INSUMO' | 'LOTE';

/** E7 #3: qué cambió, de qué a qué, quién lo hizo y cuándo. */
export interface Cambio {
  id: number;
  fecha: string;
  usuario: string | null;
  tipoEntidad: TipoEntidad;
  entidadId: number;
  entidadCodigo: string;
  tipoCambio: TipoCambio;
  campo: string | null;
  /** La frase entera: "Corrigió la fecha de vencimiento: 27/11/2026 → 29/10/2026". */
  resumen: string;
  valorAnterior: string | null;
  valorNuevo: string | null;
}

// --- usuarios ---------------------------------------------------------------

/** Un usuario del restaurante, tal como lo lista el dueño. */
export interface Usuario {
  id: number;
  username: string;
  nombre: string;
  email: string;
  role: Rol;
  rolEtiqueta: string;
  enabled: boolean;
}

export interface UsuarioNuevo {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  role: Rol;
}
