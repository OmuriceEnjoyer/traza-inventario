import { useState } from 'react';
import type { Lote, Nivel } from '../../types';

/**
 * Una fila de "Vence primero", como en el prototipo: barra de color a la
 * izquierda, fondo tenue, y la etiqueta de tiempo en una píldora.
 *
 * <p>El texto va siempre en tinta sobre los fondos tenues — blanco ahí no se
 * lee. Y la etiqueta ("Vence mañana") la manda la API: aquí solo se elige el
 * color.
 *
 * <p>"Ya la usé" gasta la compra entera de un toque, que es el caso de siempre
 * en esta lista: lo que vence hoy se usa hoy. Al lado, "Usé una parte" para
 * cuando sobró algo, porque si no la única salida era irse a "− Usé" y volver
 * a elegir el insumo que ya estaba en pantalla.
 */
const FONDOS: Record<Nivel, string> = {
  ROJO: 'bg-rojo-sue',
  AMBAR: 'bg-ambar-sue',
  VERDE: 'bg-verde-sue',
  NEUTRO: 'bg-superficie',
};

const BARRAS: Record<Nivel, string> = {
  ROJO: 'bg-rojo',
  AMBAR: 'bg-ambar',
  VERDE: 'bg-verde',
  NEUTRO: 'bg-borde',
};

interface FilaVencimientoProps {
  lote: Lote;
  onUsar: (lote: Lote, cantidad?: number) => void;
  usando: boolean;
}

export function FilaVencimiento({ lote, onUsar, usando }: FilaVencimientoProps) {
  const [parcial, setParcial] = useState(false);
  const [cantidad, setCantidad] = useState('');

  const valor = Number(cantidad);
  const valida = cantidad !== '' && valor > 0 && valor <= lote.cantidadRestante;

  const registrarParte = () => {
    if (!valida) return;
    onUsar(lote, valor);
    setParcial(false);
    setCantidad('');
  };

  return (
    <li className={`flex overflow-hidden rounded-tarjeta ${FONDOS[lote.nivel]}`}>
      <span className={`w-1.5 shrink-0 ${BARRAS[lote.nivel]}`} aria-hidden />

      <div className="flex min-w-0 flex-1 flex-wrap items-center gap-x-4 gap-y-2 p-3 md:flex-nowrap md:p-4">
        <div className="min-w-0 flex-1">
          <p className="truncate font-semibold text-tinta">{lote.insumoNombre}</p>
          <p className="text-sm text-tinta-sue md:hidden">{lote.cantidadEtiqueta}</p>
        </div>

        <p className="hidden shrink-0 text-sm text-tinta-sue md:block">{lote.cantidadEtiqueta}</p>

        <span className="shrink-0 rounded-full bg-superficie px-3 py-1 text-xs font-semibold text-tinta">
          {lote.etiqueta}
        </span>

        {parcial ? (
          <div className="flex shrink-0 items-center gap-2">
            <label className="flex items-center gap-2">
              <span className="sr-only">Cuánto usaste de {lote.insumoNombre}</span>
              <input
                type="number"
                inputMode="decimal"
                min="0"
                max={lote.cantidadRestante}
                step="0.1"
                autoFocus
                value={cantidad}
                onChange={(e) => setCantidad(e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && registrarParte()}
                placeholder={String(lote.cantidadRestante)}
                className="toque w-24 rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
              />
            </label>
            <button
              type="button"
              onClick={registrarParte}
              disabled={!valida || usando}
              className="toque rounded-xl bg-verde px-4 text-sm font-semibold text-superficie disabled:opacity-50"
            >
              Registrar
            </button>
            <button
              type="button"
              onClick={() => setParcial(false)}
              className="toque rounded-xl px-2 text-sm font-medium text-tinta underline underline-offset-4"
            >
              Cancelar
            </button>
          </div>
        ) : (
          <div className="flex shrink-0 items-center gap-2">
            <button
              type="button"
              onClick={() => setParcial(true)}
              disabled={usando}
              className="toque rounded-xl border border-tinta/25 px-3 text-sm font-medium text-tinta disabled:opacity-60"
            >
              Usé una parte
            </button>
            <button
              type="button"
              onClick={() => onUsar(lote)}
              disabled={usando}
              className="toque rounded-xl bg-verde px-4 text-sm font-semibold text-superficie transition-colors hover:bg-verde/90 disabled:opacity-60"
            >
              {usando ? 'Registrando…' : 'Ya la usé'}
            </button>
          </div>
        )}
      </div>
    </li>
  );
}
