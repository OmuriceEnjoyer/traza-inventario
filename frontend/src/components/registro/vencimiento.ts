import { sumarDias, sumarMeses } from '../../utils/fechas';

/** Lo que se elige: la fecha que se manda y cómo se lee en el resumen. */
export interface Vencimiento {
  fecha: string | null;
  etiqueta: string;
}

/**
 * Las cuatro opciones del prototipo más "No vence", que hacía falta para los
 * no perecibles (D32): un saco de papa no tiene fecha y obligar a inventarle
 * una ensuciaría las alertas.
 *
 * <p>Todas se calculan sobre el día que manda la API, nunca sobre el reloj del
 * navegador.
 */
export function opcionesVencimiento(hoy: string): Vencimiento[] {
  return [
    { fecha: sumarDias(hoy, 7), etiqueta: 'vence en 1 semana' },
    { fecha: sumarMeses(hoy, 1), etiqueta: 'vence en 1 mes' },
    { fecha: sumarMeses(hoy, 3), etiqueta: 'vence en 3 meses' },
    { fecha: null, etiqueta: 'no vence' },
  ];
}

export const TEXTOS_VENCIMIENTO = ['En 1 semana', 'En 1 mes', 'En 3 meses', 'No vence'];
