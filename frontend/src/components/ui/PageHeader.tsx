import type { ReactNode } from 'react';

interface PageHeaderProps {
  title: string;
  /** La línea de ayuda es obligatoria (E7 #4): cada sección dice en una frase qué muestra y qué hacer. */
  ayuda: string;
  /** Texto suelto a la derecha, como la fecha de hoy en Inicio. */
  aside?: ReactNode;
  acciones?: ReactNode;
}

export function PageHeader({ title, ayuda, aside, acciones }: PageHeaderProps) {
  return (
    <header className="mb-5">
      <div className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1">
        <h1 className="font-display text-2xl font-bold text-tinta md:text-3xl">{title}</h1>
        {aside && <p className="text-sm text-tinta-sue">{aside}</p>}
      </div>
      <p className="mt-1 max-w-2xl text-sm text-tinta-sue">{ayuda}</p>
      {acciones && <div className="mt-4 flex flex-wrap items-center gap-3">{acciones}</div>}
    </header>
  );
}
