import { apiClient } from './apiClient';
import type { Inicio } from '../types';

export async function obtenerInicio(): Promise<Inicio> {
  const { data } = await apiClient.get<Inicio>('/inicio');
  return data;
}
