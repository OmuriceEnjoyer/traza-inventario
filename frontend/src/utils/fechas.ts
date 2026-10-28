/**
 * Cuentas con fechas en formato ISO (`2026-10-27`), siempre en UTC por dentro.
 *
 * <p>Nunca se parte de `new Date()`: el día de hoy lo manda la API, que lo
 * calcula en `America/Lima`. La tablet del restaurante puede tener la hora
 * corrida y el vencimiento es justo el dato que no puede salir mal.
 *
 * <p>Se usa `Date.UTC` a propósito: `new Date('2026-10-27')` se interpreta como
 * medianoche UTC y, al leerla con los getters locales, en Lima devuelve el día
 * anterior.
 */

function aPartes(iso: string): [number, number, number] {
  const [anio, mes, dia] = iso.split('-').map(Number);
  return [anio, mes - 1, dia];
}

function aIso(fecha: Date): string {
  return fecha.toISOString().slice(0, 10);
}

export function sumarDias(iso: string, dias: number): string {
  const [anio, mes, dia] = aPartes(iso);
  return aIso(new Date(Date.UTC(anio, mes, dia + dias)));
}

/**
 * Suma meses respetando el fin de mes: el 31 de enero más un mes es el 28 o 29
 * de febrero, no el 2 o 3 de marzo.
 */
export function sumarMeses(iso: string, meses: number): string {
  const [anio, mes, dia] = aPartes(iso);
  const destino = new Date(Date.UTC(anio, mes + meses, 1));
  const ultimoDia = new Date(
    Date.UTC(destino.getUTCFullYear(), destino.getUTCMonth() + 1, 0),
  ).getUTCDate();
  return aIso(new Date(Date.UTC(destino.getUTCFullYear(), destino.getUTCMonth(), Math.min(dia, ultimoDia))));
}

const MESES = [
  'enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio',
  'julio', 'agosto', 'setiembre', 'octubre', 'noviembre', 'diciembre',
];

/** "27 de octubre", que es como se lee una ficha de vencimiento. */
export function fechaLarga(iso: string): string {
  const [, mes, dia] = aPartes(iso);
  return `${dia} de ${MESES[mes]}`;
}

/** "27/10/2026", para los campos y las tablas. */
export function fechaCorta(iso: string): string {
  const [anio, mes, dia] = aPartes(iso);
  return `${String(dia).padStart(2, '0')}/${String(mes + 1).padStart(2, '0')}/${anio}`;
}

/** "27/10/2026, 8:15 p. m." a partir de un LocalDateTime de la API. */
export function fechaHora(iso: string): string {
  const [fecha, hora = ''] = iso.split('T');
  const [h, m] = hora.split(':');
  if (!h) return fechaCorta(fecha);
  const horas = Number(h);
  const sufijo = horas < 12 ? 'a. m.' : 'p. m.';
  const doce = horas % 12 === 0 ? 12 : horas % 12;
  return `${fechaCorta(fecha)}, ${doce}:${m} ${sufijo}`;
}

/** Soles con dos decimales: "S/ 45.00". */
export function soles(monto: number): string {
  return `S/ ${monto.toFixed(2)}`;
}
