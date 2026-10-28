import type { ReactNode } from 'react';

interface SeccionProps {
  titulo: string;
  /** Qué muestra y qué hacer con ello, en una línea (E7 #4). Obligatoria. */
  ayuda: string;
  /** Lo que se dice cuando no hay nada que mostrar. Nunca un cero inventado. */
  vacio?: string;
  hayDatos: boolean;
  acciones?: ReactNode;
  children: ReactNode;
}

/** Un bloque de la pantalla Compras: título, línea de ayuda y contenido. */
export function Seccion({ titulo, ayuda, vacio, hayDatos, acciones, children }: SeccionProps) {
  return (
    <section className="rounded-tarjeta border border-borde bg-superficie p-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h2 className="font-display text-lg font-bold text-tinta md:text-xl">{titulo}</h2>
        {acciones}
      </div>
      <p className="mt-1 text-sm text-tinta-sue">{ayuda}</p>
      <div className="mt-3">
        {hayDatos ? children : <p className="text-sm text-tinta">{vacio}</p>}
      </div>
    </section>
  );
}
