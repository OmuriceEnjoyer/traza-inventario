import { useCallback, useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { listarAlertas, marcarLeida, marcarMalograda, marcarUsada } from '../api/alertas';
import { mensajeDeError } from '../api/errores';
import { avisarConDeshacer } from '../utils/deshacer';
import type { Alerta } from '../types';

/**
 * Las alertas y sus acciones de un toque.
 *
 * <p>Tras resolver una se vuelve a pedir la lista: usar un lote puede cerrar
 * su alerta de vencimiento y, de paso, abrir una de stock bajo (D15), así que
 * recargar es más fiable que tachar la fila a mano.
 */
export function useAlertas() {
  const [alertas, setAlertas] = useState<Alerta[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [resolviendo, setResolviendo] = useState<number | null>(null);

  const cargar = useCallback(async () => {
    try {
      const datos = await listarAlertas();
      setAlertas(datos);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudieron cargar las alertas.'));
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

  const resolver = useCallback(
    async (alerta: Alerta, accion: 'usada' | 'malograda') => {
      setResolviendo(alerta.id);
      try {
        const resultado =
          accion === 'usada' ? await marcarUsada(alerta.id) : await marcarMalograda(alerta.id);

        if (resultado.movimientoCreado) {
          avisarConDeshacer(
            accion === 'usada'
              ? `Anotado: usaste ${alerta.insumoNombre}`
              : `Anotado: se botó ${alerta.insumoNombre}`,
            resultado.movimiento ? [resultado.movimiento.id] : [],
            cargar,
          );
        } else {
          // El lote ya estaba cerrado y esa perdida se conto al vencer (D30):
          // no es un error, solo se cerro la alerta. Y como no se creo ningun
          // movimiento, tampoco sale "Deshacer": no hay nada que deshacer.
          toast('Ya figuraba como vencida: esa pérdida ya estaba contada', { icon: 'ℹ️' });
        }
        await cargar();
      } catch (e) {
        toast.error(mensajeDeError(e, 'No se pudo registrar.'));
      } finally {
        setResolviendo(null);
      }
    },
    [cargar],
  );

  const marcarTodasLeidas = useCallback(async () => {
    const nuevas = alertas.filter((a) => !a.leida);
    if (nuevas.length === 0) return;
    try {
      await Promise.all(nuevas.map((a) => marcarLeida(a.id)));
      await cargar();
    } catch (e) {
      toast.error(mensajeDeError(e, 'No se pudieron marcar como leídas.'));
    }
  }, [alertas, cargar]);

  return {
    alertas,
    nuevas: alertas.filter((a) => !a.leida).length,
    cargando,
    error,
    recargar,
    resolver,
    resolviendo,
    marcarTodasLeidas,
  };
}
