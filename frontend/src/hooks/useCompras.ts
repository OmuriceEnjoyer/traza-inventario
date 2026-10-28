import { useCallback, useEffect, useState } from 'react';
import { listaDeCompras, resumenDeCompras } from '../api/compras';
import { obtenerHoy } from '../api/hoy';
import { mensajeDeError } from '../api/errores';
import type { ItemCompra, ResumenCompras } from '../types';

/** Los cuatro bloques de "Para tu próxima compra" (D22), en dos peticiones. */
export function useCompras() {
  const [lista, setLista] = useState<ItemCompra[]>([]);
  const [resumen, setResumen] = useState<ResumenCompras | null>(null);
  const [hoy, setHoy] = useState<string | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      const [items, datos, fecha] = await Promise.all([
        listaDeCompras(),
        resumenDeCompras(),
        obtenerHoy(),
      ]);
      setLista(items);
      setResumen(datos);
      setHoy(fecha);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudo cargar Compras.'));
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  const recargar = useCallback(() => {
    setCargando(true);
    void cargar();
  }, [cargar]);

  return { lista, resumen, hoy, cargando, error, recargar, refrescar: cargar };
}
