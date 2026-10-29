import { Link } from 'react-router-dom';
import { FilaVencimiento } from '../components/inicio/FilaVencimiento';
import { EmptyState } from '../components/ui/EmptyState';
import { MensajeError } from '../components/ui/MensajeError';
import { LeyendaColores } from '../components/ui/LeyendaColores';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';
import { StatCard } from '../components/ui/StatCard';
import { useInicio } from '../hooks/useInicio';

/** La fecha tal como la diría alguien: "martes 27 de octubre". */
function fechaLarga(iso: string): string {
  const fecha = new Date(`${iso}T00:00:00`);
  return fecha.toLocaleDateString('es-PE', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });
}

export function Inicio() {
  const { inicio, cargando, error, recargar, usarLote, usando } = useInicio();

  return (
    <div>
      <PageHeader
        title="Inicio"
        ayuda="Toca «Ya la usé» si gastaste la compra entera, o «Usé una parte» si sobró algo."
        aside={inicio ? fechaLarga(inicio.fecha) : undefined}
      />

      <LeyendaColores />

      {error && <MensajeError mensaje={error} onReintentar={() => void recargar()} />}

      {cargando && !inicio && (
        <div>
          <div className="grid grid-cols-3 gap-2 sm:gap-3">
            <Skeleton className="h-24" />
            <Skeleton className="h-24" />
            <Skeleton className="h-24" />
          </div>
          <div className="mt-7 space-y-2">
            <Skeleton className="h-16" />
            <Skeleton className="h-16" />
            <Skeleton className="h-16" />
          </div>
        </div>
      )}

      {inicio && (
        <>
          {/* Los tres contadores cuentan insumos, no lotes (D5). El segundo se
              llama "Por comprar" y no "Stock bajo" (D13). */}
          <div className="grid grid-cols-3 gap-2 sm:gap-3">
            <StatCard
              valor={inicio.vencenEstaSemana}
              etiqueta="Vencen esta semana"
              tono={inicio.vencenEstaSemana > 0 ? 'rojo' : 'neutro'}
            />
            {/* Ambar es "queda poco"; si algo esta en cero ya no queda poco,
                no queda nada, y eso es rojo. La palabra lo dice al lado, que
                el color nunca va solo (regla 2 de CLAUDE.md). D41. */}
            <StatCard
              valor={inicio.porComprar}
              etiqueta={
                inicio.agotados === 0
                  ? 'Por comprar'
                  : `Por comprar · ${inicio.agotados} agotado${inicio.agotados === 1 ? '' : 's'}`
              }
              tono={
                inicio.agotados > 0 ? 'rojo' : inicio.porComprar > 0 ? 'ambar' : 'neutro'
              }
            />
            <StatCard valor={inicio.todoBien} etiqueta="Todo bien" tono="verde" />
          </div>

          <section className="mt-7">
            <h2 className="mb-3 font-display text-lg font-bold text-tinta">Vence primero</h2>

            {inicio.vencePrimero.length === 0 ? (
              <EmptyState
                message="No hay nada por vencer"
                description="Cuando registres una compra con fecha de vencimiento, aparecerá aquí."
              />
            ) : (
              <>
                <ul className="space-y-2">
                  {inicio.vencePrimero.map((lote) => (
                    <FilaVencimiento
                      key={lote.id}
                      lote={lote}
                      onUsar={(l, cantidad) => void usarLote(l, cantidad)}
                      usando={usando === lote.id}
                    />
                  ))}
                </ul>

                {/* D10: Inicio muestra 10, con un "ver todos". */}
                {inicio.totalPorVencer > inicio.vencePrimero.length && (
                  <Link
                    to="/stock"
                    className="toque -ml-2 mt-2 inline-flex items-center px-2 text-sm font-semibold text-acento-fuerte underline underline-offset-4"
                  >
                    Ver los {inicio.totalPorVencer} que vencen
                  </Link>
                )}
              </>
            )}
          </section>
        </>
      )}
    </div>
  );
}
