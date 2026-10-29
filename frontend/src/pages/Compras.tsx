import { useCompras } from '../hooks/useCompras';
import { ListaDeCompras } from '../components/compras/ListaDeCompras';
import { CuantoTeDura } from '../components/compras/CuantoTeDura';
import { ComprandoDeMas } from '../components/compras/ComprandoDeMas';
import { LoQueSeBoto } from '../components/compras/LoQueSeBoto';
import { MensajeError } from '../components/ui/MensajeError';
import { LeyendaColores } from '../components/ui/LeyendaColores';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';

/**
 * "Para tu próxima compra" (D22): los cuatro bloques de `producto.md` §4, en
 * el orden en que se usan antes de ir al mercado. No hay medallas; solo lo que
 * pasó de verdad y qué hacer con eso.
 */
export function Compras() {
  const { lista, resumen, hoy, cargando, error, recargar, refrescar } = useCompras();

  return (
    <div>
      <PageHeader
        title="Compras"
        ayuda="Lo que conviene llevar en la próxima compra, con lo que de verdad usas y lo que se botó."
      />

      <LeyendaColores />

      {error && <MensajeError mensaje={error} onReintentar={recargar} />}

      {cargando && (
        <div className="space-y-3">
          <Skeleton className="h-40" />
          <Skeleton className="h-40" />
          <Skeleton className="h-28" />
        </div>
      )}

      {!cargando && !error && resumen && hoy && (
        <div className="space-y-3">
          <ListaDeCompras items={lista} hoy={hoy} onRegistrado={refrescar} />
          <CuantoTeDura cobertura={resumen.cobertura} />
          <ComprandoDeMas compraDeMas={resumen.compraDeMas} />
          <LoQueSeBoto botado={resumen.botado} />
        </div>
      )}
    </div>
  );
}
