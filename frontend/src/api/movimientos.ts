import { apiClient } from './apiClient';
import type { ResultadoUso } from '../types';

/** "Ya la usé" sobre un lote concreto. Sin cantidad se usa todo lo que queda. */
export async function usarLote(loteId: number, cantidad?: string): Promise<ResultadoUso> {
  const { data } = await apiClient.post<ResultadoUso>('/movimientos/uso-lote', {
    loteId,
    cantidad,
  });
  return data;
}
