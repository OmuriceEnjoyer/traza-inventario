import { useCallback, useEffect, useMemo, useState } from 'react';
import { listarInsumos } from '../api/insumos';
import { mensajeDeError } from '../api/errores';
import type { EstadoStock, Insumo } from '../types';

/**
 * Lo que hay que atender primero va primero. La API devuelve los insumos por
 * nombre; quien abre Stock no quiere un listín alfabético, quiere ver de una
 * vez lo que está en rojo (D1).
 */
const GRAVEDAD: Record<EstadoStock, number> = {
  STOCK_BAJO: 0,
  QUEDA_POCO: 1,
  BIEN: 2,
};

/**
 * Los datos de la pantalla Stock.
 *
 * <p>El buscador filtra **en el cliente**: un restaurante pequeño maneja
 * decenas de insumos, no miles, así que responde a cada tecla sin ida y vuelta.
 * Busca por nombre y también por código (E7 #2).
 */
export function useStock() {
  const [insumos, setInsumos] = useState<Insumo[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [texto, setTexto] = useState('');

  const cargar = useCallback(async () => {
    try {
      const datos = await listarInsumos();
      setInsumos(datos);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudo cargar el stock.'));
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada. Es el caso
    // normal de pedir datos al montar.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  const recargar = useCallback(() => {
    setCargando(true);
    void cargar();
  }, [cargar]);

  const filtrados = useMemo(() => {
    const busca = texto.trim().toLowerCase();
    const encontrados = busca
      ? insumos.filter(
          (i) => i.nombre.toLowerCase().includes(busca) || i.codigo.toLowerCase().includes(busca),
        )
      : insumos;

    // Stock bajo → Queda poco → Bien, y alfabético dentro de cada grupo, con
    // localeCompare para que la ñ y las tildes queden donde las espera un
    // hispanohablante.
    return [...encontrados].sort(
      (a, b) =>
        GRAVEDAD[a.estadoStock] - GRAVEDAD[b.estadoStock] ||
        a.nombre.localeCompare(b.nombre, 'es'),
    );
  }, [insumos, texto]);

  return {
    insumos: filtrados,
    total: insumos.length,
    cargando,
    error,
    recargar,
    texto,
    setTexto,
  };
}
