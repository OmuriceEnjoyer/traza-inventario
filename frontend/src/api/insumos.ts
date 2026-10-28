import { apiClient } from './apiClient';
import type {
  Cambio,
  Insumo,
  InsumoDetalle,
  InsumoFrecuente,
  NuevoInsumo,
  UnidadInfo,
} from '../types';

export async function listarInsumos(): Promise<Insumo[]> {
  const { data } = await apiClient.get<Insumo[]>('/insumos');
  return data;
}

/** La columna 1 de la pantalla de 3 toques: los más movidos primero. */
export async function listarFrecuentes(limite = 8): Promise<InsumoFrecuente[]> {
  const { data } = await apiClient.get<InsumoFrecuente[]>('/insumos/frecuentes', {
    params: { limite },
  });
  return data;
}

export async function obtenerInsumo(id: number): Promise<InsumoDetalle> {
  const { data } = await apiClient.get<InsumoDetalle>(`/insumos/${id}`);
  return data;
}

export async function historialDeInsumo(id: number): Promise<Cambio[]> {
  const { data } = await apiClient.get<Cambio[]>(`/insumos/${id}/historial`);
  return data;
}

/** Solo dueño (D31): el mínimo y el costo de referencia son decisiones suyas. */
export async function crearInsumo(insumo: NuevoInsumo): Promise<Insumo> {
  const { data } = await apiClient.post<Insumo>('/insumos', insumo);
  return data;
}

export async function editarInsumo(id: number, insumo: NuevoInsumo): Promise<Insumo> {
  const { data } = await apiClient.put<Insumo>(`/insumos/${id}`, insumo);
  return data;
}

/** Las 16 unidades con su texto; la tabla vive en el backend (D6). */
export async function listarUnidades(): Promise<UnidadInfo[]> {
  const { data } = await apiClient.get<UnidadInfo[]>('/insumos/unidades');
  return data;
}
