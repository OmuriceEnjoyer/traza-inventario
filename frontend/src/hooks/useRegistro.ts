import { useCallback, useEffect, useMemo, useState } from 'react';
import { listarFrecuentes, listarInsumos, listarUnidades } from '../api/insumos';
import { obtenerHoy } from '../api/hoy';
import { mensajeDeError } from '../api/errores';
import type { Insumo, InsumoFrecuente, Unidad, UnidadInfo } from '../types';

/**
 * Lo que necesitan las dos pantallas de registro: los insumos que se ofrecen
 * (los más movidos primero) y el día de hoy según la API.
 *
 * <p>También trae el stock de cada insumo, para que "− Usé" pueda decir
 * "Hay 8 kg" antes de que el usuario elija una cantidad.
 */
export function useRegistro() {
  const [frecuentes, setFrecuentes] = useState<InsumoFrecuente[]>([]);
  const [stock, setStock] = useState<Record<number, Insumo>>({});
  const [unidades, setUnidades] = useState<UnidadInfo[]>([]);
  const [hoy, setHoy] = useState<string | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      const [lista, insumos, texto, fecha] = await Promise.all([
        listarFrecuentes(12),
        listarInsumos(),
        listarUnidades(),
        obtenerHoy(),
      ]);
      setFrecuentes(lista);
      setStock(Object.fromEntries(insumos.map((i) => [i.id, i])));
      setUnidades(texto);
      setHoy(fecha);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudieron cargar los insumos.'));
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

  /**
   * "1 balde" / "3 baldes" para una cantidad tecleada. El singular y el plural
   * salen de la API (D6): aquí no hay una segunda tabla de unidades.
   */
  const etiquetar = useMemo(() => {
    const porValor = new Map(unidades.map((u) => [u.valor, u]));
    return (valor: number, unidad: Unidad): string => {
      const texto = porValor.get(unidad);
      if (!texto) return String(valor);
      return `${valor} ${valor === 1 ? texto.singular : texto.plural}`;
    };
  }, [unidades]);

  /** Tras dar de baja: fuera de la lista sin recargar la pantalla entera. */
  const quitarDeLaLista = useCallback((id: number) => {
    setFrecuentes((previos) => previos.filter((p) => p.id !== id));
  }, []);

  return {
    frecuentes,
    stock,
    hoy,
    cargando,
    error,
    recargar,
    etiquetar,
    quitarDeLaLista,
  };
}
