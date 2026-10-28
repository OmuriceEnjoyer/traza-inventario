import { BarraNivel } from '../ui/BarraNivel';
import { EstadoBadge } from '../ui/EstadoBadge';
import type { Insumo } from '../../types';

/**
 * Una fila de la tabla Stock.
 *
 * <p>En escritorio es la rejilla del prototipo (Insumo · Hay · Mínimo · Nivel ·
 * Estado). En celular se apila: no hay tabla que desbordar, así que no aparece
 * scroll horizontal a 375 px.
 */
export function FilaStock({ insumo }: { insumo: Insumo }) {
  return (
    <li className="rounded-tarjeta border border-borde bg-superficie p-3 md:p-0">
      {/* Celular: apilado */}
      <div className="md:hidden">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="truncate font-semibold text-tinta">{insumo.nombre}</p>
            <p className="text-xs text-tinta-sue">#{insumo.codigo}</p>
          </div>
          <EstadoBadge estado={insumo.estadoStock} etiqueta={insumo.estadoEtiqueta} />
        </div>
        <p className="mt-2 text-sm text-tinta-sue">
          Hay <span className="font-medium text-tinta">{insumo.hayEtiqueta}</span> · Mínimo{' '}
          {insumo.minimoEtiqueta}
        </p>
        <div className="mt-2">
          <BarraNivel
            nivelPct={insumo.nivelPct}
            estado={insumo.estadoStock}
            descripcion={`${insumo.nombre}: ${insumo.hayEtiqueta} de un mínimo de ${insumo.minimoEtiqueta}`}
          />
        </div>
      </div>

      {/* Escritorio: las 5 columnas del prototipo */}
      <div className="hidden items-center gap-4 px-4 py-3 md:grid md:grid-cols-[2fr_1fr_1fr_2fr_auto]">
        <div className="min-w-0">
          <p className="truncate font-semibold text-tinta">{insumo.nombre}</p>
          <p className="text-xs text-tinta-sue">#{insumo.codigo}</p>
        </div>
        <p className="text-sm text-tinta">{insumo.hayEtiqueta}</p>
        <p className="text-sm text-tinta-sue">{insumo.minimoEtiqueta}</p>
        <BarraNivel
          nivelPct={insumo.nivelPct}
          estado={insumo.estadoStock}
          descripcion={`${insumo.nombre}: ${insumo.hayEtiqueta} de un mínimo de ${insumo.minimoEtiqueta}`}
        />
        <div className="justify-self-end">
          <EstadoBadge estado={insumo.estadoStock} etiqueta={insumo.estadoEtiqueta} />
        </div>
      </div>
    </li>
  );
}
