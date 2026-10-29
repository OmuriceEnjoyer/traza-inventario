import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Pencil } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { useInsumo } from '../hooks/useInsumo';
import { DarDeBaja } from '../components/insumo/DarDeBaja';
import { EditarInsumo } from '../components/insumo/EditarInsumo';
import { FilaLote } from '../components/insumo/FilaLote';
import { Historial } from '../components/insumo/Historial';
import { BarraNivel } from '../components/ui/BarraNivel';
import { EstadoBadge } from '../components/ui/EstadoBadge';
import { MensajeError } from '../components/ui/MensajeError';
import { PageHeader } from '../components/ui/PageHeader';
import { Seccion } from '../components/ui/Seccion';
import { Skeleton } from '../components/ui/Skeleton';

/**
 * El detalle de un insumo: destino de "Ajustar mínimo" de Compras, del "Ver"
 * de Alertas y del toast de "Ya la usé". Aquí se corrige lo que se registró
 * mal (E7 #1) y se ve quién cambió qué (E7 #3).
 */
export function InsumoDetalle() {
  const { id } = useParams();
  const navegar = useNavigate();
  const { user } = useAuth();
  const { detalle, historial, cargando, error, recargar, guardarInsumo, guardarLote } = useInsumo(
    Number(id),
  );
  const [editando, setEditando] = useState(false);

  if (cargando) {
    return (
      <div className="space-y-3">
        <Skeleton className="h-24" />
        <Skeleton className="h-40" />
      </div>
    );
  }

  if (error || !detalle) {
    return <MensajeError mensaje={error ?? 'No se encontró el insumo.'} onReintentar={recargar} />;
  }

  const { insumo, lotes, ultimosMovimientos } = detalle;
  const vigentes = lotes.filter((l) => l.estado === 'VIGENTE');
  const cerrados = lotes.filter((l) => l.estado !== 'VIGENTE');

  return (
    <div>
      <Link
        to="/stock"
        className="toque -ml-2 mb-1 inline-flex items-center gap-1 px-2 text-sm font-medium text-tinta-sue hover:text-tinta"
      >
        <ArrowLeft size={16} aria-hidden />
        Stock
      </Link>

      <PageHeader
        title={insumo.nombre}
        ayuda="Lo que queda de cada compra y lo que se ha corregido. Toca «Corregir» si algo se registró mal."
        aside={`#${insumo.codigo}`}
      />

      <section className="rounded-tarjeta border border-borde bg-superficie p-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="font-display text-2xl font-bold text-tinta">{insumo.hayEtiqueta}</p>
            <p className="text-sm text-tinta-sue">Tu mínimo es {insumo.minimoEtiqueta}</p>
          </div>
          <EstadoBadge estado={insumo.estadoStock} etiqueta={insumo.estadoEtiqueta} />
        </div>
        <div className="mt-3">
          <BarraNivel
            nivelPct={insumo.nivelPct}
            estado={insumo.estadoStock}
            descripcion={`${insumo.nombre}: ${insumo.hayEtiqueta} de un mínimo de ${insumo.minimoEtiqueta}`}
          />
        </div>

        {/* Editar el insumo es del dueno: al encargado no se le ensena el
            boton, en vez de dejarlo chocar con un 403. */}
        {user?.role === 'DUENO' &&
          (editando ? (
            <EditarInsumo
              insumo={insumo}
              onGuardar={guardarInsumo}
              onCerrar={() => setEditando(false)}
            />
          ) : (
            <div className="mt-3 flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setEditando(true)}
                className="toque inline-flex items-center gap-2 rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
              >
                <Pencil size={16} aria-hidden />
                Editar insumo
              </button>
              <DarDeBaja
                id={insumo.id}
                nombre={insumo.nombre}
                onHecho={() => navegar('/stock')}
              />
            </div>
          ))}
      </section>

      <div className="mt-3 space-y-3">
        <Seccion
          titulo="Compras"
          ayuda="Lo que queda de cada compra. Corrige la cantidad o la fecha si te equivocaste al registrarla."
          vacio="Todavía no hay compras registradas de este insumo."
          hayDatos={lotes.length > 0}
        >
          <ul className="space-y-2">
            {vigentes.map((lote) => (
              <FilaLote key={lote.id} lote={lote} onGuardar={guardarLote} />
            ))}
          </ul>

          {vigentes.length === 0 && cerrados.length > 0 && (
            <p className="text-sm text-tinta">
              No queda nada de este insumo. Abajo están las compras anteriores.
            </p>
          )}

          {/* Las compras cerradas se pliegan: son historia y, desplegadas,
              empujaban fuera de pantalla lo que todavia esta en la cocina. */}
          {cerrados.length > 0 && (
            <details className="mt-3">
              <summary className="toque flex cursor-pointer items-center text-sm font-medium text-tinta-sue">
                Compras anteriores ({cerrados.length})
              </summary>
              <ul className="mt-2 space-y-2">
                {cerrados.map((lote) => (
                  <FilaLote key={lote.id} lote={lote} cerrado onGuardar={guardarLote} />
                ))}
              </ul>
            </details>
          )}
        </Seccion>

        <Seccion
          titulo="Últimos movimientos"
          ayuda="Lo que entró y salió, de lo más reciente. Para corregir algo, usa «Corregir» en la compra."
          vacio="Todavía no hay movimientos."
          hayDatos={ultimosMovimientos.length > 0}
        >
          <ul className="space-y-1">
            {ultimosMovimientos.map((m) => (
              <li key={m.id} className="flex flex-wrap justify-between gap-x-3 text-sm text-tinta">
                <span>
                  {m.cantidadEtiqueta}
                  {m.loteCodigo && <span className="text-tinta-sue"> · lote #{m.loteCodigo}</span>}
                </span>
                <span className="text-tinta-sue">
                  {m.tipoEtiqueta} · {m.usuario ?? 'el sistema'}
                </span>
              </li>
            ))}
          </ul>
        </Seccion>

        <Seccion
          titulo="Historial de cambios"
          ayuda="Qué se cambió, de qué a qué, quién lo hizo y cuándo."
          hayDatos
        >
          <Historial cambios={historial} />
        </Seccion>
      </div>
    </div>
  );
}
