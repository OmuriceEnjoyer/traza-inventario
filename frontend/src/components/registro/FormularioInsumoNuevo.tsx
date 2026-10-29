import { useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { crearInsumo, listarUnidades } from '../../api/insumos';
import { mensajeDeError } from '../../api/errores';
import { Opcion } from './Opcion';
import type { Insumo, Unidad, UnidadInfo } from '../../types';

/**
 * "Otro…": crear un insumo sobre la marcha.
 *
 * <p>D16 obliga a pedir unidad, mínimo y costo de referencia, así que esto no
 * puede ser un solo campo. Se pide lo mínimo y con el menor tecleo posible: el
 * nombre es el único texto libre, la unidad son botones y los dos números
 * abren el teclado numérico.
 *
 * <p>Solo lo ve el dueño (D31): `POST /insumos` es suyo, y el mínimo y el
 * costo son decisiones suyas.
 */
export function FormularioInsumoNuevo({
  onCreado,
  onCancelar,
}: {
  onCreado: (insumo: Insumo) => void;
  onCancelar: () => void;
}) {
  const [unidades, setUnidades] = useState<UnidadInfo[]>([]);
  const [nombre, setNombre] = useState('');
  const [unidad, setUnidad] = useState<Unidad | null>(null);
  const [minimo, setMinimo] = useState('');
  const [costo, setCosto] = useState('');
  const [guardando, setGuardando] = useState(false);

  useEffect(() => {
    // La tabla de unidades vive en el backend (D6); aquí solo se pinta.
    listarUnidades()
      .then(setUnidades)
      .catch(() => toast.error('No se pudieron cargar las unidades.'));
  }, []);

  const laUnidad = unidades.find((u) => u.valor === unidad);
  const singular = laUnidad?.singular ?? 'unidad';
  const plural = laUnidad?.plural ?? '';

  const completo = nombre.trim() !== '' && unidad !== null && minimo !== '' && Number(costo) > 0;

  const guardar = async () => {
    if (!completo || !unidad) return;
    setGuardando(true);
    try {
      const insumo = await crearInsumo({
        nombre: nombre.trim(),
        unidad,
        minimo: Number(minimo),
        costoUnitarioReferencia: Number(costo),
      });
      toast.success(`${insumo.nombre} creado`);
      onCreado(insumo);
    } catch (e) {
      toast.error(mensajeDeError(e, 'No se pudo crear el insumo.'));
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="space-y-3 rounded-xl border border-acento-fuerte/40 bg-fondo p-3">
      <label className="block">
        <span className="text-sm font-medium text-tinta">¿Cómo se llama?</span>
        <input
          type="text"
          value={nombre}
          onChange={(e) => setNombre(e.target.value)}
          placeholder="Culantro"
          autoFocus
          className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
        />
      </label>

      <div>
        <span className="text-sm font-medium text-tinta">¿En qué se mide?</span>
        {/* Dos columnas: con tres, "mililitros" y "bidones" salian cortados
            y una unidad a medias no se entiende. */}
        <div className="mt-1 grid grid-cols-2 gap-2">
          {unidades.map((u) => (
            <Opcion
              key={u.valor}
              seleccionada={unidad === u.valor}
              onClick={() => setUnidad(u.valor)}
              textoCompleto
            >
              {u.plural}
            </Opcion>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-2 gap-2">
        <label className="block">
          <span className="text-sm font-medium text-tinta">
            Mínimo{plural && ` (${plural})`}
          </span>
          <input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.1"
            value={minimo}
            onChange={(e) => setMinimo(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
          />
        </label>
        <label className="block">
          <span className="text-sm font-medium text-tinta">Costo por {singular}</span>
          <input
            type="number"
            inputMode="decimal"
            min="0"
            step="0.5"
            value={costo}
            onChange={(e) => setCosto(e.target.value)}
            className="toque mt-1 w-full rounded-xl border border-borde bg-superficie px-3 text-base text-tinta"
          />
        </label>
      </div>
      <p className="text-xs text-tinta-sue">
        <strong className="font-semibold text-tinta">Mínimo</strong>: cuando quede menos de eso,
        Traza te avisa de que toca comprar. <strong className="font-semibold text-tinta">Costo</strong>
        : lo que te cuesta aproximadamente {singular === 'unidad' ? 'cada uno' : `un ${singular}`};
        es lo que permite que las cifras en soles de Compras no salgan en cero. Los dos se pueden
        cambiar después desde el insumo.
      </p>

      <div className="flex gap-2">
        <button
          type="button"
          onClick={() => void guardar()}
          disabled={!completo || guardando}
          className="toque flex-1 rounded-xl bg-verde px-4 text-sm font-semibold text-superficie disabled:opacity-50"
        >
          {guardando ? 'Creando…' : 'Crear y seguir'}
        </button>
        <button
          type="button"
          onClick={onCancelar}
          className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
        >
          Cancelar
        </button>
      </div>
    </div>
  );
}
