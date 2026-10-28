/**
 * Lo que devuelve la API, campo por campo.
 *
 * Las cantidades llegan como `string` porque en el backend son `BigDecimal`, y
 * aquí **no se convierten a número**: solo se muestran. Convertirlas invitaría a
 * hacer aritmética en el frontend, que es justo lo que el backend ya resolvió.
 * Para enseñarlas al usuario está siempre la versión ya pluralizada
 * (`hayEtiqueta`, `cantidadEtiqueta`…).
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
  minimo: string;
  minimoEtiqueta: string;
  stockActual: string;
  hayEtiqueta: string;
  estadoStock: EstadoStock;
  estadoEtiqueta: string;
  nivelPct: number;
  /** Concepto aparte del color (D1): manda en la lista de compras y en "Por comprar". */
  bajoElMinimo: boolean;
  proximoVencimiento: string | null;
  costoUnitarioReferencia: string;
  activo: boolean;
}

/** Una compra concreta. `etiqueta` ya viene como "Vence mañana" o "En 4 días". */
export interface Lote {
  id: number;
  codigo: string;
  insumoId: number;
  insumoNombre: string;
  unidad: Unidad;
  cantidadInicial: string;
  cantidadRestante: string;
  cantidadEtiqueta: string;
  fechaVencimiento: string | null;
  fechaRegistro: string;
  diasParaVencer: number | null;
  etiqueta: string;
  nivel: Nivel;
  estado: EstadoLote;
  costoTotal: string | null;
}

/** Los 3 contadores cuentan insumos, no lotes (D5). */
export interface Inicio {
  fecha: string;
  vencenEstaSemana: number;
  porComprar: number;
  todoBien: number;
  vencePrimero: Lote[];
  totalPorVencer: number;
}

export interface Movimiento {
  id: number;
  tipo: 'COMPRA' | 'USO' | 'MERMA' | 'AJUSTE_ENTRADA' | 'AJUSTE_SALIDA';
  esEntrada: boolean;
  insumoId: number;
  insumoNombre: string;
  unidad: Unidad;
  loteId: number | null;
  loteCodigo: string | null;
  cantidad: string;
  valorizado: string;
  usuario: string | null;
  alertaOrigenId: number | null;
  fecha: string;
  nota: string | null;
}

/** Un uso puede repartirse entre varios lotes (FEFO), de ahí la lista. */
export interface ResultadoUso {
  movimientos: Movimiento[];
  stockResultante: string;
  estadoResultante: EstadoStock;
}
