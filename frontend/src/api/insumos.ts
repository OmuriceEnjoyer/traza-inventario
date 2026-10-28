import { apiClient } from './apiClient';
import type { Insumo } from '../types';

export async function listarInsumos(): Promise<Insumo[]> {
  const { data } = await apiClient.get<Insumo[]>('/insumos');
  return data;
}
