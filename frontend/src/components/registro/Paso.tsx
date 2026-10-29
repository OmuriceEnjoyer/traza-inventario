import type { ReactNode } from 'react';

interface PasoProps {
  numero: number;
  titulo: string;
  /** Lo elegido, para que se lea de un vistazo sin bajar al resumen. */
  elegido?: string | null;
  /** Un paso que todavía no toca se ve, pero apagado. */
  activo: boolean;
  children: ReactNode;
}

/**
 * Una de las tres columnas de la pantalla de registro.
 *
 * <p>Los pasos que aún no tocan se muestran igual, atenuados: el prototipo
 * enseña los tres a la vez para que quien entra por primera vez vea en qué
 * consiste todo antes de empezar.
 */
export function Paso({ numero, titulo, elegido, activo, children }: PasoProps) {
  return (
    <section
      className={`rounded-tarjeta border border-borde bg-superficie p-4 transition-opacity ${
        activo ? '' : 'pointer-events-none opacity-45'
      }`}
      aria-disabled={!activo}
    >
      <div className="mb-3 flex items-baseline gap-2">
        <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-acento-fuerte text-sm font-bold text-superficie">
          {numero}
        </span>
        <h2 className="font-display text-lg font-bold text-tinta">{titulo}</h2>
      </div>
      {elegido && <p className="mb-3 text-base font-semibold text-acento-fuerte">{elegido}</p>}
      {children}
    </section>
  );
}
