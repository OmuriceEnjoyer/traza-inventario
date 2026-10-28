import type { ReactNode } from 'react';

/** El color acompaña al número, pero la etiqueta debajo siempre dice qué es. */
export type TonoStat = 'rojo' | 'ambar' | 'verde' | 'neutro';

const TONOS: Record<TonoStat, string> = {
  rojo: 'text-rojo',
  ambar: 'text-ambar',
  verde: 'text-verde',
  neutro: 'text-tinta',
};

interface StatCardProps {
  valor: number | string;
  etiqueta: string;
  tono?: TonoStat;
  icono?: ReactNode;
}

export function StatCard({ valor, etiqueta, tono = 'neutro', icono }: StatCardProps) {
  return (
    <div className="rounded-tarjeta border border-borde bg-superficie p-3 md:p-5">
      <div className="flex items-start justify-between gap-2">
        <p className={`font-display text-2xl font-bold md:text-4xl ${TONOS[tono]}`}>{valor}</p>
        {icono && <span className={TONOS[tono]}>{icono}</span>}
      </div>
      <p className="mt-1 text-xs text-tinta-sue md:text-sm">{etiqueta}</p>
    </div>
  );
}
