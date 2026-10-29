import { useAlertas } from '../hooks/useAlertas';
import { useAuth } from '../contexts/AuthContext';
import { TarjetaAlerta } from '../components/alertas/TarjetaAlerta';
import { PanelComoTeAvisamos } from '../components/alertas/PanelComoTeAvisamos';
import { EmptyState } from '../components/ui/EmptyState';
import { MensajeError } from '../components/ui/MensajeError';
import { LeyendaColores } from '../components/ui/LeyendaColores';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';

/**
 * `producto.md` §3: avisos de vencimiento y de stock bajo, cada uno con su
 * acción de un toque.
 */
export function Alertas() {
  const { user } = useAuth();
  const { alertas, nuevas, cargando, error, recargar, resolver, resolviendo, marcarTodasLeidas } =
    useAlertas();

  return (
    <div>
      <PageHeader
        title="Alertas"
        ayuda="Lo que está por vencer y lo que se está acabando. Resuelve cada aviso con un toque."
        aside={nuevas > 0 ? `${nuevas} ${nuevas === 1 ? 'aviso nuevo' : 'avisos nuevos'}` : null}
        acciones={
          nuevas > 0 ? (
            <button
              type="button"
              onClick={() => void marcarTodasLeidas()}
              className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
            >
              Marcar como leídas
            </button>
          ) : null
        }
      />

      <LeyendaColores />

      {error && <MensajeError mensaje={error} onReintentar={recargar} />}

      {cargando && (
        <div className="space-y-2">
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
          <Skeleton className="h-28" />
        </div>
      )}

      {!cargando && !error && (
        <>
          {alertas.length === 0 ? (
            <EmptyState
              message="Ningún aviso pendiente"
              description="Nada vence en los próximos días y nada está bajo su mínimo."
            />
          ) : (
            <ul className="space-y-3">
              {alertas.map((alerta) => (
                <TarjetaAlerta
                  key={alerta.id}
                  alerta={alerta}
                  ocupada={resolviendo === alerta.id}
                  onUsada={() => void resolver(alerta, 'usada')}
                  onMalograda={() => void resolver(alerta, 'malograda')}
                />
              ))}
            </ul>
          )}

          {/* La configuracion es del dueno: al encargado le responderia 403. */}
          {user?.role === 'DUENO' && <PanelComoTeAvisamos />}
        </>
      )}
    </div>
  );
}
