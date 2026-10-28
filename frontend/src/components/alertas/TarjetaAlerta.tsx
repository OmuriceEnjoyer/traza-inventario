import { Link } from 'react-router-dom';
import { AlertTriangle, PackageX, ShoppingBasket } from 'lucide-react';
import type { Alerta, Nivel, TipoAlerta } from '../../types';

/**
 * Una alerta, con su color y **el texto que manda la API**: el mensaje ya viene
 * armado ("Vence mañana: Salsa de ají · 5 baldes · úsala primero").
 *
 * <p>Las alertas de stock bajo no traen nivel, así que el color sale del tipo.
 * Nunca va solo: al lado está siempre la palabra.
 */
const TONOS: Record<Nivel, string> = {
  ROJO: 'border-rojo/40 bg-rojo-sue',
  AMBAR: 'border-ambar/50 bg-ambar-sue',
  VERDE: 'border-verde/40 bg-verde-sue',
  NEUTRO: 'border-borde bg-superficie',
};

const ICONOS: Record<TipoAlerta, typeof AlertTriangle> = {
  VENCE_PRONTO: AlertTriangle,
  VENCIDO: PackageX,
  STOCK_BAJO: ShoppingBasket,
};

function tonoDe(alerta: Alerta): string {
  if (alerta.nivel) return TONOS[alerta.nivel];
  return alerta.tipo === 'STOCK_BAJO' ? TONOS.ROJO : TONOS.NEUTRO;
}

interface TarjetaAlertaProps {
  alerta: Alerta;
  ocupada: boolean;
  onUsada: () => void;
  onMalograda: () => void;
}

export function TarjetaAlerta({ alerta, ocupada, onUsada, onMalograda }: TarjetaAlertaProps) {
  const Icono = ICONOS[alerta.tipo];

  return (
    <li className={`rounded-tarjeta border p-4 ${tonoDe(alerta)}`}>
      <div className="flex items-start gap-3">
        <Icono size={20} className="mt-0.5 shrink-0 text-tinta" aria-hidden />
        <div className="min-w-0 flex-1">
          <p className="font-medium text-tinta">{alerta.mensaje}</p>
          <p className="mt-0.5 text-xs text-tinta-sue">
            {alerta.etiqueta ?? 'Stock bajo'}
            {alerta.loteCodigo && ` · lote #${alerta.loteCodigo}`}
            {!alerta.leida && ' · nuevo'}
          </p>
        </div>
      </div>

      <div className="mt-3 flex flex-wrap gap-2">
        {alerta.acciones.includes('YA_LA_USE') && (
          <button
            type="button"
            onClick={onUsada}
            disabled={ocupada}
            className="toque rounded-xl bg-verde px-4 text-sm font-semibold text-superficie disabled:opacity-50"
          >
            Ya la usé
          </button>
        )}

        {alerta.acciones.includes('SE_MALOGRO') && (
          <button
            type="button"
            onClick={onMalograda}
            disabled={ocupada}
            className="toque rounded-xl border border-tinta/25 bg-superficie px-4 text-sm font-semibold text-tinta disabled:opacity-50"
          >
            Se malogró
          </button>
        )}

        {/* D20: no hay nada que marcar, la lista se deriva del minimo. */}
        {alerta.acciones.includes('AGREGAR_A_COMPRAS') && (
          <Link
            to="/compras"
            className="toque inline-flex items-center rounded-xl bg-acento-fuerte px-4 text-sm font-semibold text-superficie"
          >
            Agregar a compras
          </Link>
        )}

        <Link
          to={`/stock/${alerta.insumoId}`}
          className="toque inline-flex items-center rounded-xl px-3 text-sm font-medium text-tinta underline decoration-tinta/30 underline-offset-4"
        >
          Ver
        </Link>
      </div>
    </li>
  );
}
