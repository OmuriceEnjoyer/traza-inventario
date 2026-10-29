import { useCallback, useEffect, useMemo, useState } from 'react';
import { historialGeneral } from '../api/usuarios';
import { listarInsumos } from '../api/insumos';
import { mensajeDeError } from '../api/errores';
import { Historial as ListaDeCambios } from '../components/insumo/Historial';
import { MensajeError } from '../components/ui/MensajeError';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';
import type { Cambio, Insumo, TipoEntidad } from '../types';

/**
 * La vista general del historial (E7 #3), solo del dueño (D7).
 *
 * <p>Los filtros de fecha los resuelve la API; el de insumo se aplica aquí
 * porque un cambio de lote guarda el id del lote, no el del insumo: filtrar
 * por insumo en el backend obligaría a cruzar las dos tablas en cada consulta,
 * y un restaurante pequeño tiene cientos de filas de historial, no millones.
 */
export function Historial() {
  const [cambios, setCambios] = useState<Cambio[]>([]);
  const [insumos, setInsumos] = useState<Insumo[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tipoEntidad, setTipoEntidad] = useState<TipoEntidad | ''>('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [insumoId, setInsumoId] = useState('');

  const cargar = useCallback(async () => {
    try {
      const [filas, lista] = await Promise.all([
        historialGeneral({
          tipoEntidad: tipoEntidad === '' ? undefined : tipoEntidad,
          desde: desde || undefined,
          hasta: hasta || undefined,
        }),
        listarInsumos(),
      ]);
      setCambios(filas);
      setInsumos(lista);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudo cargar el historial.'));
    } finally {
      setCargando(false);
    }
  }, [tipoEntidad, desde, hasta]);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  /** Los códigos de los lotes de un insumo, para poder filtrar por él. */
  const filtrados = useMemo(() => {
    if (insumoId === '') return cambios;
    const insumo = insumos.find((i) => String(i.id) === insumoId);
    if (!insumo) return cambios;
    return cambios.filter(
      (c) =>
        (c.tipoEntidad === 'INSUMO' && c.entidadId === insumo.id) ||
        (c.tipoEntidad === 'LOTE' && (c.resumen ?? '').includes(insumo.nombre)),
    );
  }, [cambios, insumoId, insumos]);

  return (
    <div>
      <PageHeader
        title="Historial"
        ayuda="Todo lo que se ha corregido en tu restaurante: qué cambió, quién lo hizo y cuándo."
      />

      <div className="mb-4 grid gap-3 rounded-tarjeta border border-borde bg-superficie p-4 sm:grid-cols-2 lg:grid-cols-4">
        <label className="block">
          <span className="text-sm font-medium text-tinta">Insumo</span>
          <select
            value={insumoId}
            onChange={(e) => setInsumoId(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
          >
            <option value="">Todos</option>
            {insumos.map((i) => (
              <option key={i.id} value={i.id}>
                {i.nombre}
              </option>
            ))}
          </select>
        </label>

        <label className="block">
          <span className="text-sm font-medium text-tinta">Qué</span>
          <select
            value={tipoEntidad}
            onChange={(e) => setTipoEntidad(e.target.value as TipoEntidad | '')}
            className="toque mt-1 w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
          >
            <option value="">Todo</option>
            <option value="INSUMO">Insumos</option>
            <option value="LOTE">Compras</option>
          </select>
        </label>

        <label className="block">
          <span className="text-sm font-medium text-tinta">Desde</span>
          <input
            type="date"
            value={desde}
            onChange={(e) => setDesde(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
          />
        </label>

        <label className="block">
          <span className="text-sm font-medium text-tinta">Hasta</span>
          <input
            type="date"
            value={hasta}
            onChange={(e) => setHasta(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
          />
        </label>
      </div>

      {error && <MensajeError mensaje={error} onReintentar={cargar} />}

      {cargando && (
        <div className="space-y-2">
          <Skeleton className="h-14" />
          <Skeleton className="h-14" />
          <Skeleton className="h-14" />
        </div>
      )}

      {!cargando && !error && (
        <div className="rounded-tarjeta border border-borde bg-superficie p-4">
          {filtrados.length === 0 ? (
            <p className="text-sm text-tinta">Nada que mostrar con esos filtros.</p>
          ) : (
            <>
              <p className="mb-3 text-sm text-tinta-sue">
                {filtrados.length} {filtrados.length === 1 ? 'cambio' : 'cambios'}
              </p>
              <ListaDeCambios cambios={filtrados} />
            </>
          )}
        </div>
      )}
    </div>
  );
}
