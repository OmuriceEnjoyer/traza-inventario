import { useState } from 'react';
import toast from 'react-hot-toast';
import { Check, Send } from 'lucide-react';
import { marcarComprado } from '../../api/compras';
import { mensajeDeError } from '../../api/errores';
import { ElegirVencimiento } from '../registro/ElegirVencimiento';
import { opcionesVencimiento } from '../registro/vencimiento';
import type { Vencimiento } from '../registro/vencimiento';
import { Seccion } from '../ui/Seccion';
import type { ItemCompra } from '../../types';

/**
 * §4.1 "Qué comprar para volver a tu mínimo".
 *
 * <p>Cada insumo marcado lleva **su propio vencimiento**: una compra de pollo y
 * una de papa no vencen el mismo día, y mandarlas con una sola fecha habría
 * sido un dato falso. En los insumos que nunca han tenido lote con fecha viene
 * preseleccionado "No vence", para que lo normal no cueste ningún toque.
 */
export function ListaDeCompras({
  items,
  hoy,
  onRegistrado,
}: {
  items: ItemCompra[];
  hoy: string;
  onRegistrado: () => Promise<void> | void;
}) {
  const sinVencimiento = opcionesVencimiento(hoy).find((o) => o.fecha === null)!;

  const [marcados, setMarcados] = useState<Record<number, Vencimiento | null>>({});
  const [guardando, setGuardando] = useState(false);

  const alternar = (item: ItemCompra) => {
    setMarcados((previos) => {
      const copia = { ...previos };
      if (item.insumoId in copia) {
        delete copia[item.insumoId];
      } else {
        copia[item.insumoId] = item.usaVencimiento ? null : sinVencimiento;
      }
      return copia;
    });
  };

  const elegidos = items.filter((i) => i.insumoId in marcados);
  const faltaFecha = elegidos.some((i) => marcados[i.insumoId] === null);

  const registrar = async () => {
    setGuardando(true);
    try {
      const lotes = await marcarComprado(
        elegidos.map((i) => ({
          insumoId: i.insumoId,
          cantidad: i.comprar,
          fechaVencimiento: marcados[i.insumoId]?.fecha ?? null,
        })),
      );
      toast.success(
        lotes.length === 1
          ? `Registrado: ${lotes[0].cantidadEtiqueta} de ${lotes[0].insumoNombre}`
          : `Registradas ${lotes.length} compras`,
      );
      setMarcados({});
      await onRegistrado();
    } catch (e) {
      toast.error(mensajeDeError(e, 'No se pudo registrar la compra.'));
    } finally {
      setGuardando(false);
    }
  };

  /**
   * wa.me abre WhatsApp con el texto escrito; no usa la API de WhatsApp, que
   * exige verificación de Meta y está fuera de alcance.
   */
  const enviarPorWhatsApp = () => {
    const lineas = (elegidos.length > 0 ? elegidos : items).map(
      (i) => `• ${i.nombre}: ${i.comprarEtiqueta.replace('Comprar ', '')}`,
    );
    const texto = `Lista de compras:\n${lineas.join('\n')}`;
    window.open(`https://wa.me/?text=${encodeURIComponent(texto)}`, '_blank', 'noopener');
  };

  return (
    <Seccion
      titulo="Lista de compras"
      ayuda="Lo que está bajo tu mínimo y cuánto comprar para volver a él. Marca lo que ya compraste."
      vacio="Nada que comprar: todo está sobre tu mínimo."
      hayDatos={items.length > 0}
      acciones={
        items.length > 0 ? (
          <button
            type="button"
            onClick={enviarPorWhatsApp}
            className="toque inline-flex items-center gap-2 rounded-xl border border-tinta/25 px-3 text-sm font-medium text-tinta"
          >
            <Send size={16} aria-hidden />
            Enviar por WhatsApp
          </button>
        ) : null
      }
    >
      <ul className="space-y-2">
        {items.map((item) => {
          const marcado = item.insumoId in marcados;
          return (
            <li key={item.insumoId} className="rounded-xl border border-borde bg-fondo p-3">
              <label className="flex cursor-pointer items-start gap-3">
                <input
                  type="checkbox"
                  checked={marcado}
                  onChange={() => alternar(item)}
                  /* La casilla se ve de 24 px, pero lo que se toca es la fila
                     entera: la etiqueta envuelve el nombre y los numeros. */
                  className="mt-0.5 h-6 w-6 shrink-0 accent-[#b45532]"
                />
                <span className="min-w-0 flex-1">
                  <span className="block font-semibold text-tinta">{item.nombre}</span>
                  <span className="block text-sm text-tinta-sue">
                    Hay {item.hayEtiqueta} · Mínimo {item.minimoEtiqueta} ·{' '}
                    <span className="font-semibold text-tinta">{item.comprarEtiqueta}</span>
                  </span>
                  {item.etiquetaCobertura && (
                    <span className="block text-xs text-tinta-sue">{item.etiquetaCobertura}</span>
                  )}
                </span>
              </label>

              {marcado && (
                <div className="mt-3 border-t border-borde pt-3">
                  <p className="mb-2 text-sm font-medium text-tinta">
                    ¿Cuándo vence lo que compraste?
                  </p>
                  <ElegirVencimiento
                    hoy={hoy}
                    valor={marcados[item.insumoId]}
                    onElegir={(v) =>
                      setMarcados((previos) => ({ ...previos, [item.insumoId]: v }))
                    }
                    compacto
                  />
                </div>
              )}
            </li>
          );
        })}
      </ul>

      {elegidos.length > 0 && (
        <div className="mt-3 flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={() => void registrar()}
            disabled={faltaFecha || guardando}
            className="toque inline-flex items-center gap-2 rounded-xl bg-verde px-5 text-sm font-semibold text-superficie disabled:opacity-50"
          >
            <Check size={18} aria-hidden />
            {guardando ? 'Registrando…' : `Marcar como comprado (${elegidos.length})`}
          </button>
          {faltaFecha && (
            <p className="text-sm text-tinta-sue">Elige el vencimiento de cada uno.</p>
          )}
        </div>
      )}
    </Seccion>
  );
}
