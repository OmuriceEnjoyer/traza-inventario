import { fechaHora } from '../../utils/fechas';
import type { Cambio, TipoCambio } from '../../types';

const ACCIONES: Record<TipoCambio, string> = {
  CREACION: 'Creó',
  EDICION: 'Cambió',
  ELIMINACION: 'Eliminó',
};

/**
 * E7 #3: qué cambió, de qué a qué, quién lo hizo y cuándo. Lo ve cualquiera de
 * los dos roles para el insumo que abre; el historial general sigue siendo del
 * dueño (D7).
 */
export function Historial({ cambios }: { cambios: Cambio[] }) {
  if (cambios.length === 0) {
    return <p className="text-sm text-tinta">Todavía no se ha corregido nada de este insumo.</p>;
  }

  return (
    <ol className="space-y-2">
      {cambios.map((c) => (
        <li key={c.id} className="border-l-2 border-borde pl-3 text-sm">
          <p className="text-tinta">
            {ACCIONES[c.tipoCambio]}
            {c.campo && <> <span className="font-medium">{c.campo}</span></>}
            {c.tipoCambio === 'EDICION' && (
              <>
                : <span className="text-tinta-sue">{c.valorAnterior ?? '—'}</span> →{' '}
                <span className="font-medium">{c.valorNuevo ?? '—'}</span>
              </>
            )}
            <span className="text-tinta-sue"> · {c.entidadCodigo}</span>
          </p>
          <p className="text-xs text-tinta-sue">
            {c.usuario ?? 'el sistema'} · {fechaHora(c.fecha)}
          </p>
        </li>
      ))}
    </ol>
  );
}
