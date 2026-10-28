import { useState } from 'react';
import { Opcion } from './Opcion';
import { opcionesVencimiento, TEXTOS_VENCIMIENTO } from './vencimiento';
import type { Vencimiento } from './vencimiento';
import { fechaLarga } from '../../utils/fechas';

interface ElegirVencimientoProps {
  hoy: string;
  valor: Vencimiento | null;
  onElegir: (vencimiento: Vencimiento) => void;
  /** En fila y sin la fecha al lado, para las filas de la lista de compras. */
  compacto?: boolean;
}

/** El paso 3 del prototipo: cuatro opciones simples y una fecha a mano. */
export function ElegirVencimiento({
  hoy,
  valor,
  onElegir,
  compacto = false,
}: ElegirVencimientoProps) {
  const [eligiendoFecha, setEligiendoFecha] = useState(false);
  const opciones = opcionesVencimiento(hoy);

  return (
    <div className={compacto ? 'flex flex-wrap gap-2' : 'space-y-2'}>
      {opciones.map((opcion, i) => (
        <Opcion
          key={TEXTOS_VENCIMIENTO[i]}
          seleccionada={!eligiendoFecha && valor?.etiqueta === opcion.etiqueta}
          onClick={() => {
            setEligiendoFecha(false);
            onElegir(opcion);
          }}
          detalle={!compacto && opcion.fecha ? fechaLarga(opcion.fecha) : undefined}
          auto={compacto}
        >
          {TEXTOS_VENCIMIENTO[i]}
        </Opcion>
      ))}

      <Opcion seleccionada={eligiendoFecha} onClick={() => setEligiendoFecha(true)} auto={compacto}>
        Elegir fecha
      </Opcion>

      {eligiendoFecha && (
        <label className={compacto ? 'block w-full' : 'block'}>
          <span className="sr-only">Fecha de vencimiento</span>
          <input
            type="date"
            min={hoy}
            value={valor?.fecha ?? ''}
            onChange={(e) =>
              onElegir({
                fecha: e.target.value,
                etiqueta: e.target.value ? `vence el ${fechaLarga(e.target.value)}` : '',
              })
            }
            className="toque w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
          />
        </label>
      )}
    </div>
  );
}
