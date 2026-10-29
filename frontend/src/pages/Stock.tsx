import { Link } from 'react-router-dom';
import { Minus, Plus, Search } from 'lucide-react';
import { FilaStock } from '../components/stock/FilaStock';
import { COLUMNAS_STOCK } from '../components/stock/rejilla';
import { EmptyState } from '../components/ui/EmptyState';
import { MensajeError } from '../components/ui/MensajeError';
import { LeyendaColores } from '../components/ui/LeyendaColores';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';
import { useStock } from '../hooks/useStock';

export function Stock() {
  const { insumos, total, cargando, error, recargar, texto, setTexto } = useStock();

  return (
    <div>
      <PageHeader
        title="Stock"
        ayuda="Lo que tienes frente a tu mínimo. El color y la palabra dicen cómo está cada insumo."
        acciones={
          /* En celular el buscador baja a su propia fila, a ancho completo: en
             la misma linea que los dos botones quedaba un campo de dos palabras
             en el que no se ve lo que se escribe. */
          <div className="flex w-full flex-col gap-3 md:flex-row md:items-center">
            <div className="flex gap-3">
              {/* La pantalla de 3 toques es F4b; por ahora llevan a la provisional. */}
              <Link
                to="/stock/nuevo"
                className="toque inline-flex items-center gap-2 rounded-xl bg-verde px-4 text-sm font-semibold text-superficie transition-colors hover:bg-verde/90"
              >
                <Plus size={18} aria-hidden />
                Compré
              </Link>
              <Link
                to="/stock/usar"
                className="toque inline-flex items-center gap-2 rounded-xl border border-tinta/25 px-4 text-sm font-semibold text-tinta transition-colors hover:bg-tinta/5"
              >
                <Minus size={18} aria-hidden />
                Usé
              </Link>
            </div>

            <label className="relative w-full md:ml-auto md:w-72">
              <span className="sr-only">Buscar insumo</span>
              <Search
                size={18}
                aria-hidden
                className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-tinta-sue"
              />
              <input
                type="search"
                value={texto}
                onChange={(e) => setTexto(e.target.value)}
                placeholder="Buscar insumo…"
                className="toque w-full rounded-xl border border-borde bg-superficie pl-10 pr-3 text-sm text-tinta placeholder:text-tinta-sue focus:outline-none"
              />
            </label>
          </div>
        }
      />

      <LeyendaColores />

      {error && <MensajeError mensaje={error} onReintentar={() => void recargar()} />}

      {cargando && (
        <div className="space-y-2">
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
          <Skeleton className="h-16" />
        </div>
      )}

      {!cargando && !error && (
        <>
          {/* Cabecera de columnas solo en escritorio: en celular cada fila se explica sola. */}
          {insumos.length > 0 && (
            <div
              /* El borde transparente compensa el de 1 px de cada fila: sin el,
                 la cabecera arrancaba un pixel a la izquierda de las columnas. */
              className={`hidden gap-4 border border-transparent px-4 pb-2 text-xs font-semibold uppercase tracking-wide text-tinta-sue md:grid ${COLUMNAS_STOCK}`}
            >
              <span>Insumo</span>
              <span>Hay</span>
              <span>Mínimo</span>
              <span>Nivel</span>
              <span>Estado</span>
            </div>
          )}

          {insumos.length === 0 ? (
            <EmptyState
              message={texto ? 'Ningún insumo coincide' : 'Todavía no hay insumos'}
              description={
                texto
                  ? `No se encontró "${texto}". Prueba con otro nombre o con el código.`
                  : 'Registra tu primera compra con «Compré» y aparecerá aquí.'
              }
            />
          ) : (
            <ul className="space-y-2">
              {insumos.map((insumo) => (
                <FilaStock key={insumo.id} insumo={insumo} />
              ))}
            </ul>
          )}

          {texto && insumos.length > 0 && (
            <p className="mt-3 text-sm text-tinta-sue">
              {insumos.length} de {total} insumos
            </p>
          )}
        </>
      )}
    </div>
  );
}
