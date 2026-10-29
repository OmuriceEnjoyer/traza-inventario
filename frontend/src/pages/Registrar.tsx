import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Trash2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { registrarCompra } from '../api/lotes';
import { usarInsumo } from '../api/movimientos';
import { mensajeDeError } from '../api/errores';
import { avisarConDeshacer } from '../utils/deshacer';
import { useAuth } from '../contexts/AuthContext';
import { useRegistro } from '../hooks/useRegistro';
import { DarDeBaja } from '../components/insumo/DarDeBaja';
import { Paso } from '../components/registro/Paso';
import { Opcion } from '../components/registro/Opcion';
import { ElegirVencimiento } from '../components/registro/ElegirVencimiento';
import type { Vencimiento } from '../components/registro/vencimiento';
import { FormularioInsumoNuevo } from '../components/registro/FormularioInsumoNuevo';
import { MensajeError } from '../components/ui/MensajeError';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';
import type {
  CantidadFrecuente,
  InsumoFrecuente,
  NuevoInsumo,
  UnidadInfo,
} from '../types';

type Modo = 'compra' | 'uso';

/** Id del insumo que todavía no existe: nace con la compra (D39). */
const BORRADOR = -1;

const TEXTOS = {
  compra: {
    titulo: 'Registrar compra',
    ayuda: 'Elige qué compraste, cuánto y cuándo vence. Tres toques y Guardar.',
    paso1: '¿Qué compraste?',
    guardar: 'Guardar',
  },
  uso: {
    titulo: 'Registrar uso',
    ayuda: 'Elige qué usaste y cuánto. Se descuenta de lo que vence primero.',
    paso1: '¿Qué usaste?',
    guardar: 'Guardar',
  },
} as const;

/**
 * La pantalla de 3 toques de `producto.md` §2b, en sus dos versiones: "+ Compré"
 * (insumo → cantidad → vencimiento) y "− Usé", que no pregunta vencimiento
 * porque el FEFO lo resuelve el backend.
 *
 * <p>Los tres pasos están a la vista desde el principio, como en el prototipo:
 * los que todavía no tocan se ven atenuados. Así quien entra por primera vez
 * sabe cuánto le falta antes de empezar.
 */
export function Registrar({ modo }: { modo: Modo }) {
  const textos = TEXTOS[modo];
  const navegar = useNavigate();
  const { user } = useAuth();
  const {
    frecuentes,
    stock,
    hoy,
    cargando,
    error,
    recargar,
    etiquetar,
    quitarDeLaLista,
  } = useRegistro();

  const [insumo, setInsumo] = useState<InsumoFrecuente | null>(null);
  const [cantidad, setCantidad] = useState<CantidadFrecuente | null>(null);
  const [vencimiento, setVencimiento] = useState<Vencimiento | null>(null);
  const [otraCantidad, setOtraCantidad] = useState(false);
  const [creandoInsumo, setCreandoInsumo] = useState(false);
  const [borrador, setBorrador] = useState<NuevoInsumo | null>(null);
  const [bajaDe, setBajaDe] = useState<number | null>(null);
  const [confirmandoSalida, setConfirmandoSalida] = useState(false);
  const [guardando, setGuardando] = useState(false);

  /* Dar de baja es del dueño (D31) y solo tiene sentido en la lista de
     compra: en "− Usé" lo que estorba es no encontrar lo que ya tienes. */
  const puedeDarDeBaja = user?.role === 'DUENO' && modo === 'compra';

  const elInsumo = insumo ? stock[insumo.id] : null;

  /**
   * Las cantidades de "− Usé" son otras que las de compra (D32): se compra de
   * cinco en cinco y se usa de uno en uno. Arriba van "Todo lo que queda" y el
   * 1, que son los dos casos de siempre.
   */
  const cantidades = useMemo<CantidadFrecuente[]>(() => {
    if (!insumo) return [];
    if (modo === 'compra') return insumo.cantidadesFrecuentes;

    const opciones: CantidadFrecuente[] = [];
    if (elInsumo && elInsumo.stockActual > 0) {
      opciones.push({ valor: elInsumo.stockActual, etiqueta: `Todo lo que queda (${elInsumo.hayEtiqueta})` });
    }
    opciones.push({ valor: 1, etiqueta: etiquetar(1, insumo.unidad) });
    for (const c of insumo.cantidadesUsoFrecuentes) {
      if (c.valor !== 1) opciones.push(c);
    }
    return opciones;
  }, [insumo, modo, elInsumo, etiquetar]);

  const listo =
    insumo !== null && cantidad !== null && (modo === 'uso' || vencimiento !== null);

  /** Lo tecleado que se perdería al salir: el aviso de D39 se apoya en esto. */
  const hayCambios = borrador !== null || insumo !== null || creandoInsumo;

  const elegirInsumo = (nuevo: InsumoFrecuente) => {
    setInsumo(nuevo);
    setCantidad(null);
    setVencimiento(null);
    setOtraCantidad(false);
  };

  /**
   * El insumo nuevo todavía no existe en la base (D39): entra como borrador,
   * elegido y a la vista en la lista, y nace cuando se guarda la compra. Las
   * cantidades que se ofrecen son las de su unidad (D38), que vienen con la
   * tabla de unidades y no hay que inventar aquí.
   */
  const insumoEnBorrador = (datos: NuevoInsumo, unidadInfo: UnidadInfo) => {
    setCreandoInsumo(false);
    setBorrador(datos);
    elegirInsumo({
      id: BORRADOR,
      codigo: 'nuevo',
      nombre: datos.nombre,
      unidad: datos.unidad,
      cantidadesFrecuentes: unidadInfo.cantidadesSugeridas.map((valor) => ({
        valor,
        etiqueta: etiquetar(valor, datos.unidad),
      })),
      cantidadesUsoFrecuentes: [],
    });
  };

  /**
   * Soltar todo lo tecleado y volver a Stock. Si hay algo a medias pregunta
   * antes, y pregunta en la pantalla: un diálogo del navegador no se parece a
   * nada de lo que hay en Traza.
   */
  const cancelar = () => {
    if (hayCambios && !confirmandoSalida) {
      setConfirmandoSalida(true);
      return;
    }
    navegar('/stock');
  };

  const guardar = async () => {
    if (!insumo || !cantidad) return;
    setGuardando(true);
    try {
      if (modo === 'compra') {
        const lote = await registrarCompra({
          ...(borrador ? { insumoNuevo: borrador } : { insumoId: insumo.id }),
          cantidad: cantidad.valor,
          fechaVencimiento: vencimiento?.fecha ?? null,
        });
        toast.success(`Registrado: ${lote.cantidadEtiqueta} de ${lote.insumoNombre}`);
      } else {
        const resultado = await usarInsumo(insumo.id, cantidad.valor);
        const lotes = resultado.movimientos.length;
        avisarConDeshacer(
          `Anotado: ${cantidad.etiqueta} de ${insumo.nombre}` +
            (lotes > 1 ? ` (de ${lotes} compras)` : ''),
          resultado.movimientos.map((m) => m.id),
          () => {},
        );
      }
      navegar('/stock');
    } catch (e) {
      // El backend contesta con su propio texto ("Solo quedan 8 kg de Pollo"),
      // que dice mas que un "no se pudo guardar".
      toast.error(mensajeDeError(e, 'No se pudo guardar.'));
    } finally {
      setGuardando(false);
    }
  };

  const resumen = insumo && cantidad
    ? [insumo.nombre, cantidad.etiqueta, modo === 'compra' ? vencimiento?.etiqueta : null]
        .filter(Boolean)
        .join(' · ')
    : null;

  return (
    <div>
      <PageHeader title={textos.titulo} ayuda={textos.ayuda} aside="Paso 1 de 1" />

      {error && <MensajeError mensaje={error} onReintentar={recargar} />}

      {cargando && (
        <div className="grid gap-3 md:grid-cols-3">
          <Skeleton className="h-64" />
          <Skeleton className="h-64" />
          <Skeleton className="h-64" />
        </div>
      )}

      {!cargando && !error && hoy && (
        <>
          <div className={`grid gap-3 ${modo === 'compra' ? 'md:grid-cols-3' : 'md:grid-cols-2'}`}>
            <Paso numero={1} titulo={textos.paso1} activo elegido={insumo?.nombre}>
              {creandoInsumo ? (
                <FormularioInsumoNuevo
                  onListo={insumoEnBorrador}
                  onCancelar={() => setCreandoInsumo(false)}
                />
              ) : (
                <div className="space-y-2">
                  {/* El insumo que se acaba de escribir todavía no está en la
                      lista —no existe hasta que se guarde la compra (D39)—,
                      pero tiene que verse como los demás y no solo como el
                      rótulo pequeño de arriba, o parece que se perdió. */}
                  {insumo?.id === BORRADOR && (
                    <Opcion seleccionada onClick={() => {}} detalle="nuevo">
                      {insumo.nombre}
                    </Opcion>
                  )}

                  {frecuentes.map((f) =>
                    bajaDe === f.id ? (
                      <DarDeBaja
                        key={f.id}
                        id={f.id}
                        nombre={f.nombre}
                        empiezaPreguntando
                        onCancelar={() => setBajaDe(null)}
                        onHecho={() => {
                          quitarDeLaLista(f.id);
                          setBajaDe(null);
                          if (insumo?.id === f.id) setInsumo(null);
                        }}
                      />
                    ) : (
                      <Opcion
                        key={f.id}
                        seleccionada={insumo?.id === f.id}
                        onClick={() => elegirInsumo(f)}
                        detalle={modo === 'uso' ? stock[f.id]?.hayEtiqueta : `#${f.codigo}`}
                        /* Quitar una sugerencia que sobra, sin ir hasta la
                           ficha. Solo el dueño: la baja es suya (D31). */
                        accion={
                          puedeDarDeBaja ? (
                            <button
                              type="button"
                              onClick={() => setBajaDe(f.id)}
                              aria-label={`Dejar de usar ${f.nombre}`}
                              className="toque shrink-0 rounded-xl border border-borde px-3 text-tinta-sue hover:border-rojo hover:text-rojo"
                            >
                              <Trash2 size={18} aria-hidden />
                            </button>
                          ) : undefined
                        }
                      >
                        {f.nombre}
                      </Opcion>
                    ),
                  )}

                  {modo === 'compra' &&
                    (user?.role === 'DUENO' ? (
                      <Opcion onClick={() => setCreandoInsumo(true)}>Otro…</Opcion>
                    ) : (
                      // D31: crear un insumo es del dueño, porque fija el
                      // mínimo y el costo de referencia (D16).
                      <p className="pt-1 text-sm text-tinta-sue">
                        ¿Falta un insumo? Pídeselo al dueño.
                      </p>
                    ))}
                </div>
              )}
            </Paso>

            <Paso
              numero={2}
              titulo="¿Cuánto?"
              activo={insumo !== null}
              elegido={
                modo === 'uso' && elInsumo ? `Hay ${elInsumo.hayEtiqueta}` : cantidad?.etiqueta
              }
            >
              <div className="space-y-2">
                {cantidades.map((c) => (
                  <Opcion
                    key={`${c.valor}-${c.etiqueta}`}
                    seleccionada={!otraCantidad && cantidad?.etiqueta === c.etiqueta}
                    onClick={() => {
                      setOtraCantidad(false);
                      setCantidad(c);
                    }}
                  >
                    {c.etiqueta}
                  </Opcion>
                ))}

                <Opcion seleccionada={otraCantidad} onClick={() => setOtraCantidad(true)}>
                  Otra cantidad
                </Opcion>

                {otraCantidad && insumo && (
                  <label className="block">
                    <span className="sr-only">Cantidad</span>
                    <input
                      type="number"
                      inputMode="decimal"
                      min="0"
                      step="0.5"
                      autoFocus
                      value={cantidad?.valor ?? ''}
                      onChange={(e) => {
                        const valor = Number(e.target.value);
                        setCantidad(
                          e.target.value === ''
                            ? null
                            : { valor, etiqueta: etiquetar(valor, insumo.unidad) },
                        );
                      }}
                      className="toque w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
                    />
                  </label>
                )}
              </div>
            </Paso>

            {modo === 'compra' && (
              <Paso
                numero={3}
                titulo="¿Cuándo vence?"
                activo={cantidad !== null}
                elegido={vencimiento?.etiqueta}
              >
                <ElegirVencimiento hoy={hoy} valor={vencimiento} onElegir={setVencimiento} />
              </Paso>
            )}
          </div>

          <div className="mt-4 flex flex-col gap-3 rounded-tarjeta border border-borde bg-superficie p-4 sm:flex-row sm:items-center sm:justify-between">
            <p className="text-base text-tinta">
              {resumen ?? <span className="text-tinta-sue">Elige para ver el resumen aquí.</span>}
            </p>
            <div className="flex gap-2">
              {confirmandoSalida ? (
                <>
                  <span className="self-center text-sm text-tinta">
                    No se guardará nada de esto.
                  </span>
                  <button
                    type="button"
                    onClick={cancelar}
                    className="toque rounded-xl bg-rojo px-4 text-sm font-semibold text-superficie"
                  >
                    Salir igual
                  </button>
                  <button
                    type="button"
                    onClick={() => setConfirmandoSalida(false)}
                    className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
                  >
                    Seguir aquí
                  </button>
                </>
              ) : (
                <button
                  type="button"
                  onClick={cancelar}
                  className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
                >
                  Cancelar
                </button>
              )}
              <button
                type="button"
                onClick={() => void guardar()}
                disabled={!listo || guardando}
                className="toque rounded-xl bg-verde px-6 text-base font-semibold text-superficie disabled:opacity-50"
              >
                {guardando ? 'Guardando…' : textos.guardar}
              </button>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
