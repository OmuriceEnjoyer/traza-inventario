import { useState } from 'react';
import type { Insumo, NuevoInsumo } from '../../types';

/**
 * Editar el insumo: nombre, mínimo y costo de referencia. Solo dueño; al
 * encargado ni siquiera se le enseña el botón, en vez de dejarlo chocar con un
 * 403 (`PUT /insumos/{id}` es `hasRole('DUENO')`).
 *
 * <p>La unidad no se toca aquí: cambiarla convertiría 20 kg en 20 sacos sin
 * tocar ningún lote, y el historial quedaría contando una cosa distinta de lo
 * que hay.
 */
export function EditarInsumo({
  insumo,
  onGuardar,
  onCerrar,
}: {
  insumo: Insumo;
  onGuardar: (cambios: NuevoInsumo) => Promise<boolean>;
  onCerrar: () => void;
}) {
  const [nombre, setNombre] = useState(insumo.nombre);
  const [minimo, setMinimo] = useState(String(insumo.minimo));
  const [costo, setCosto] = useState(String(insumo.costoUnitarioReferencia));
  const [guardando, setGuardando] = useState(false);

  const guardar = async () => {
    setGuardando(true);
    const listo = await onGuardar({
      nombre: nombre.trim(),
      unidad: insumo.unidad,
      minimo: Number(minimo),
      costoUnitarioReferencia: Number(costo),
    });
    setGuardando(false);
    if (listo) onCerrar();
  };

  return (
    <div className="mt-3 space-y-3 rounded-xl border border-acento-fuerte/40 bg-fondo p-3">
      <label className="block">
        <span className="text-sm font-medium text-tinta">Nombre</span>
        <input
          type="text"
          value={nombre}
          onChange={(e) => setNombre(e.target.value)}
          className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
        />
      </label>

      <div className="grid grid-cols-2 gap-2">
        <label className="block">
          <span className="text-sm font-medium text-tinta">Mínimo</span>
          <input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.1"
            value={minimo}
            onChange={(e) => setMinimo(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
          />
        </label>
        <label className="block">
          <span className="text-sm font-medium text-tinta">Costo por unidad</span>
          <input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.5"
            value={costo}
            onChange={(e) => setCosto(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
          />
        </label>
      </div>
      <p className="text-xs text-tinta-sue">
        Tu <strong className="font-semibold text-tinta">mínimo</strong> es el stock por debajo del
        cual Traza avisa, no lo que compras cada vez. Ahora avisa por debajo de{' '}
        {insumo.minimoEtiqueta}.{' '}
        <strong className="font-semibold text-tinta">Costo</strong>: lo que cuesta aproximadamente,
        y es de donde salen los soles de Compras.
      </p>

      <div className="flex gap-2">
        <button
          type="button"
          onClick={() => void guardar()}
          disabled={guardando || nombre.trim() === '' || Number(costo) <= 0}
          className="toque rounded-xl bg-verde px-5 text-sm font-semibold text-superficie disabled:opacity-50"
        >
          {guardando ? 'Guardando…' : 'Guardar'}
        </button>
        <button
          type="button"
          onClick={onCerrar}
          className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
        >
          Cancelar
        </button>
      </div>
    </div>
  );
}
