import { apiClient } from './apiClient';
import type { ResultadoUso } from '../types';

/** "Ya la usé" sobre un lote concreto. Sin cantidad se usa todo lo que queda. */
export async function usarLote(loteId: number, cantidad?: number): Promise<ResultadoUso> {
  const { data } = await apiClient.post<ResultadoUso>('/movimientos/uso-lote', {
    loteId,
    cantidad,
  });
  return data;
}

/**
 * "− Usé" desde la pantalla de registro: se dice el insumo y la cantidad, y el
 * backend reparte entre lotes por FEFO. Si se pide más de lo que hay responde
 * 409 con su mensaje.
 */
export async function usarInsumo(insumoId: number, cantidad: number): Promise<ResultadoUso> {
  const { data } = await apiClient.post<ResultadoUso>('/movimientos/uso', {
    insumoId,
    cantidad,
  });
  return data;
}

/** "Se malogró" sobre un lote. Sin cantidad se bota todo lo que queda. */
export async function mermarLote(
  loteId: number,
  cantidad?: number,
  motivo?: string,
): Promise<ResultadoUso> {
  const { data } = await apiClient.post<ResultadoUso>('/movimientos/merma', {
    loteId,
    cantidad,
    motivo,
  });
  return data;
}
