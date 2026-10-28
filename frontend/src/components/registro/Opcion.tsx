import type { ReactNode } from 'react';

interface OpcionProps {
  seleccionada?: boolean;
  onClick: () => void;
  children: ReactNode;
  /** Texto pequeño a la derecha, como el código del insumo. */
  detalle?: string;
}

/**
 * Un botón de elección: grande, con la palabra entera, pensado para un dedo
 * sobre una tablet con las manos ocupadas (regla 4 de CLAUDE.md).
 */
export function Opcion({ seleccionada = false, onClick, children, detalle }: OpcionProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={seleccionada}
      className={`toque flex w-full items-center justify-between gap-2 rounded-xl border px-4 py-3 text-left text-base font-medium transition-colors ${
        seleccionada
          ? 'border-acento-fuerte bg-acento-fuerte text-superficie'
          : 'border-borde bg-fondo text-tinta hover:border-acento-fuerte'
      }`}
    >
      <span className="min-w-0 truncate">{children}</span>
      {detalle && (
        <span className={`shrink-0 text-xs ${seleccionada ? 'text-superficie/80' : 'text-tinta-sue'}`}>
          {detalle}
        </span>
      )}
    </button>
  );
}
