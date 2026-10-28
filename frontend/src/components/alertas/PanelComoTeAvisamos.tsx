import { useEffect, useState } from 'react';
import { Bell } from 'lucide-react';
import { obtenerConfiguracion } from '../../api/alertas';
import type { ConfiguracionAlerta } from '../../types';

/**
 * El panel "Cómo te avisamos" del prototipo.
 *
 * <p>Solo lo ve el dueño: `GET /configuracion-alertas` es suyo. La hora que se
 * muestra es la del **resumen diario**, no la de generación: las alertas se
 * generan de madrugada, al arrancar y en cada movimiento (D18), así que cuando
 * llega el resumen ya están al día.
 */
export function PanelComoTeAvisamos() {
  const [config, setConfig] = useState<ConfiguracionAlerta | null>(null);

  useEffect(() => {
    obtenerConfiguracion()
      .then(setConfig)
      .catch(() => setConfig(null));
  }, []);

  if (!config) return null;

  return (
    <section className="mt-6 rounded-tarjeta border border-borde bg-superficie p-4">
      <h2 className="flex items-center gap-2 font-display text-lg font-bold text-tinta">
        <Bell size={18} aria-hidden />
        Cómo te avisamos
      </h2>
      <p className="mt-1 text-sm text-tinta-sue">
        Las alertas se actualizan solas. Esta es la hora a la que te llega el resumen del día.
      </p>
      <dl className="mt-3 grid gap-2 sm:grid-cols-3">
        <div>
          <dt className="text-xs uppercase tracking-wide text-tinta-sue">En la app</dt>
          <dd className="text-sm font-medium text-tinta">{config.avisoEnApp ? 'Sí' : 'No'}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-tinta-sue">Hora del resumen</dt>
          <dd className="text-sm font-medium text-tinta">{config.horaResumenDiario.slice(0, 5)}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-tinta-sue">WhatsApp</dt>
          <dd className="text-sm font-medium text-tinta">Por validar</dd>
        </div>
      </dl>
      <p className="mt-3 text-xs text-tinta-sue">
        Te avisamos {config.diasAvisoVencimiento} días antes de que algo venza.
      </p>
    </section>
  );
}
