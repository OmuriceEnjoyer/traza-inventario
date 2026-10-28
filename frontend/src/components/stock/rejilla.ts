/**
 * Las columnas de la tabla Stock en escritorio, en un solo sitio.
 *
 * <p>Con `2fr 1fr 1fr 2fr auto` cada fila era una rejilla independiente y el
 * ancho de `auto` dependia de su propio contenido: "Stock bajo" y "Bien" no
 * miden lo mismo, asi que las columnas bailaban de una fila a otra. Con anchos
 * fijos (y la primera columna como el unico `fr`) la cabecera y todas las filas
 * calculan lo mismo y quedan alineadas.
 */
export const COLUMNAS_STOCK =
  'md:grid-cols-[minmax(0,1fr)_6.5rem_6.5rem_minmax(7rem,13rem)_7.5rem]';
