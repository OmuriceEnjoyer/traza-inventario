import { apiClient } from './apiClient';
import type { Cambio, Lote, NuevoLote } from '../types';

/** "+ Compré": una compra concreta de un insumo. */
export async function registrarCompra(lote: NuevoLote): Promise<Lote> {
  const { data } = await apiClient.post<Lote>('/lotes', lote);
  return data;
}

/**
 * E7 #1: corregir lo que se registró mal. Cambiar la fecha reevalúa las alertas
 * del lote y puede devolverlo al stock si estaba vencido por un error de dedo
 * (D21).
 */
export async function editarLote(
  id: number,
  cambios: { cantidadRestante?: number; fechaVencimiento?: string | null; costoTotal?: number },
): Promise<Lote> {
  const { data } = await apiClient.put<Lote>(`/lotes/${id}`, cambios);
  return data;
}

export async function historialDeLote(id: number): Promise<Cambio[]> {
  const { data } = await apiClient.get<Cambio[]>(`/lotes/${id}/historial`);
  return data;
}
