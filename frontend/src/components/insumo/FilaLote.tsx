import { useState } from 'react';
import { Pencil } from 'lucide-react';
import { fechaCorta } from '../../utils/fechas';
import type { EstadoLote, Lote, Nivel } from '../../types';

const TONOS: Record<Nivel, string> = {
  ROJO: 'border-rojo/40 bg-rojo-sue',
  AMBAR: 'border-ambar/50 bg-ambar-sue',
  VERDE: 'border-verde/40 bg-verde-sue',
  NEUTRO: 'border-borde bg-fondo',
};

const ESTADOS: Record<EstadoLote, string> = {
  VIGENTE: 'Vigente',
  AGOTADO: 'Agotado',
  VENCIDO: 'Vencido',
  MERMADO: 'Mermado',
};

/**
 * Un lote, con la corrección que pedía E7 #1: cantidad y fecha de vencimiento.
 *
 * <p>Las dos las puede corregir el encargado (`PUT /lotes/{id}` es de los dos
 * roles): es quien recibe la mercadería y quien se equivoca al tipear.
 *
 * <p>Un lote cerrado va en gris y sin etiqueta de urgencia: decir "Vence hoy"
 * de algo que ya se acabó es ruido. El único que conserva "Corregir" es el
 * VENCIDO, porque una fecha mal tecleada se arregla y el lote vuelve al stock
 * (D21); un AGOTADO o un MERMADO ya no tienen nada que devolver.
 */
export function FilaLote({
  lote,
  cerrado = false,
  onGuardar,
}: {
  lote: Lote;
  cerrado?: boolean;
  onGuardar: (
    loteId: number,
    cambios: { cantidadRestante?: number; fechaVencimiento?: string | null },
  ) => Promise<boolean>;
}) {
  const sePuedeCorregir = !cerrado || lote.estado === 'VENCIDO';
  const [editando, setEditando] = useState(false);
  const [cantidad, setCantidad] = useState(String(lote.cantidadRestante));
  const [fecha, setFecha] = useState(lote.fechaVencimiento ?? '');
  const [guardando, setGuardando] = useState(false);

  const guardar = async () => {
    setGuardando(true);
    const listo = await onGuardar(lote.id, {
      cantidadRestante: Number(cantidad),
      fechaVencimiento: fecha === '' ? null : fecha,
    });
    setGuardando(false);
    if (listo) setEditando(false);
  };

  return (
    <li className={`rounded-xl border p-3 ${cerrado ? 'border-borde bg-fondo' : TONOS[lote.nivel]}`}>
      <div className="flex flex-wrap items-baseline justify-between gap-x-3">
        <p className={`font-semibold ${cerrado ? 'text-tinta-sue' : 'text-tinta'}`}>
          {lote.cantidadEtiqueta}
          <span className="ml-2 text-xs font-normal text-tinta-sue">#{lote.codigo}</span>
        </p>
        <p className={`text-sm ${cerrado ? 'text-tinta-sue' : 'text-tinta'}`}>
          {cerrado ? ESTADOS[lote.estado] : `${lote.etiqueta} · ${ESTADOS[lote.estado]}`}
        </p>
      </div>
      <p className="mt-0.5 text-xs text-tinta-sue">
        Registrado el {fechaCorta(lote.fechaRegistro)}
        {lote.fechaVencimiento
          ? ` · vence el ${fechaCorta(lote.fechaVencimiento)}`
          : ' · sin fecha de vencimiento'}
      </p>

      {!sePuedeCorregir ? null : !editando ? (
        <button
          type="button"
          onClick={() => setEditando(true)}
          className="toque mt-2 inline-flex items-center gap-2 rounded-xl border border-tinta/25 bg-superficie px-3 text-sm font-medium text-tinta"
        >
          <Pencil size={15} aria-hidden />
          Corregir
        </button>
      ) : (
        <div className="mt-3 space-y-2 border-t border-borde pt-3">
          <div className="grid gap-2 sm:grid-cols-2">
            <label className="block">
              <span className="text-sm font-medium text-tinta">Cantidad que queda</span>
              <input
                type="number"
                inputMode="decimal"
                min="0"
                step="0.1"
                value={cantidad}
                onChange={(e) => setCantidad(e.target.value)}
                className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
              />
            </label>
            <label className="block">
              <span className="text-sm font-medium text-tinta">Vence el</span>
              <input
                type="date"
                value={fecha}
                onChange={(e) => setFecha(e.target.value)}
                className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
              />
            </label>
          </div>
          <p className="text-xs text-tinta-sue">
            Si la fecha estaba mal y la nueva es futura, el lote vuelve a contar como stock.
          </p>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => void guardar()}
              disabled={guardando}
              className="toque rounded-xl bg-verde px-5 text-sm font-semibold text-superficie disabled:opacity-50"
            >
              {guardando ? 'Guardando…' : 'Guardar'}
            </button>
            <button
              type="button"
              onClick={() => setEditando(false)}
              className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
            >
              Cancelar
            </button>
          </div>
        </div>
      )}
    </li>
  );
}
