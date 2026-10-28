import { apiClient } from './apiClient';
import type { ItemCompra, ItemComprado, Lote, ResumenCompras } from '../types';

/** §4.1: los insumos bajo el mínimo, con cuánto comprar de cada uno. */
export async function listaDeCompras(): Promise<ItemCompra[]> {
  const { data } = await apiClient.get<ItemCompra[]>('/compras/lista');
  return data;
}

/** §4.2, §4.3 y §4.4 en una sola petición. */
export async function resumenDeCompras(): Promise<ResumenCompras> {
  const { data } = await apiClient.get<ResumenCompras>('/compras/resumen');
  return data;
}

/** Registra las compras marcadas: cada ítem con su propio vencimiento. */
export async function marcarComprado(items: ItemComprado[]): Promise<Lote[]> {
  const { data } = await apiClient.post<Lote[]>('/compras/lista/comprado', { items });
  return data;
}
