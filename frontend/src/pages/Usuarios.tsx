import { useCallback, useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { UserPlus } from 'lucide-react';
import { cambiarEstado, crearUsuario, listarUsuarios } from '../api/usuarios';
import { mensajeDeError } from '../api/errores';
import { useAuth } from '../contexts/AuthContext';
import { MensajeError } from '../components/ui/MensajeError';
import { PageHeader } from '../components/ui/PageHeader';
import { Skeleton } from '../components/ui/Skeleton';
import type { Usuario } from '../types';

/**
 * Quién entra a Traza en este restaurante. Solo el dueño (D7).
 *
 * <p>Desactivar **no borra**: el historial tiene que seguir diciendo quién
 * registró cada compra, y un usuario borrado dejaría filas sin nombre.
 */
export function Usuarios() {
  const { user } = useAuth();
  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [creando, setCreando] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [nuevo, setNuevo] = useState({
    username: '',
    firstName: '',
    lastName: '',
    email: '',
    password: '',
  });

  const cargar = useCallback(async () => {
    try {
      setUsuarios(await listarUsuarios());
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudieron cargar los usuarios.'));
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  const completo =
    nuevo.username.trim() !== '' &&
    nuevo.firstName.trim() !== '' &&
    nuevo.lastName.trim() !== '' &&
    nuevo.email.trim() !== '' &&
    nuevo.password.length >= 8;

  const crear = async () => {
    setGuardando(true);
    try {
      const creado = await crearUsuario({ ...nuevo, role: 'ENCARGADO' });
      toast.success(`${creado.nombre} ya puede entrar`);
      setNuevo({ username: '', firstName: '', lastName: '', email: '', password: '' });
      setCreando(false);
      await cargar();
    } catch (e) {
      toast.error(mensajeDeError(e, 'No se pudo crear el usuario.'));
    } finally {
      setGuardando(false);
    }
  };

  const alternar = async (usuario: Usuario) => {
    try {
      await cambiarEstado(usuario.id, !usuario.enabled);
      toast.success(usuario.enabled ? `${usuario.nombre} ya no puede entrar` : `${usuario.nombre} vuelve a entrar`);
      await cargar();
    } catch (e) {
      // El backend tiene los cerrojos: no dejar el restaurante sin dueno y no
      // desactivarse uno mismo. Su mensaje dice cual fue.
      toast.error(mensajeDeError(e, 'No se pudo cambiar.'));
    }
  };

  return (
    <div>
      <PageHeader
        title="Usuarios"
        ayuda="Quién puede entrar a Traza en tu restaurante. Desactivar no borra lo que esa persona registró."
        acciones={
          !creando ? (
            <button
              type="button"
              onClick={() => setCreando(true)}
              className="toque inline-flex items-center gap-2 rounded-xl bg-verde px-4 text-sm font-semibold text-superficie"
            >
              <UserPlus size={18} aria-hidden />
              Agregar encargado
            </button>
          ) : null
        }
      />

      {error && <MensajeError mensaje={error} onReintentar={cargar} />}

      {creando && (
        <div className="mb-4 space-y-3 rounded-tarjeta border border-acento-fuerte/40 bg-superficie p-4">
          <h2 className="font-display text-lg font-bold text-tinta">Nuevo encargado</h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <Campo etiqueta="Nombre" valor={nuevo.firstName} onCambio={(v) => setNuevo({ ...nuevo, firstName: v })} />
            <Campo etiqueta="Apellido" valor={nuevo.lastName} onCambio={(v) => setNuevo({ ...nuevo, lastName: v })} />
            <Campo etiqueta="Usuario" valor={nuevo.username} onCambio={(v) => setNuevo({ ...nuevo, username: v })} />
            <Campo etiqueta="Correo" tipo="email" valor={nuevo.email} onCambio={(v) => setNuevo({ ...nuevo, email: v })} />
            <Campo
              etiqueta="Contraseña"
              tipo="password"
              valor={nuevo.password}
              onCambio={(v) => setNuevo({ ...nuevo, password: v })}
              ayuda="Al menos 8 caracteres, con una letra y un número."
            />
          </div>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => void crear()}
              disabled={!completo || guardando}
              className="toque rounded-xl bg-verde px-5 text-sm font-semibold text-superficie disabled:opacity-50"
            >
              {guardando ? 'Creando…' : 'Crear'}
            </button>
            <button
              type="button"
              onClick={() => setCreando(false)}
              className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
            >
              Cancelar
            </button>
          </div>
        </div>
      )}

      {cargando && (
        <div className="space-y-2">
          <Skeleton className="h-20" />
          <Skeleton className="h-20" />
        </div>
      )}

      {!cargando && !error && (
        <ul className="space-y-2">
          {usuarios.map((u) => (
            <li
              key={u.id}
              className="flex flex-wrap items-center justify-between gap-3 rounded-tarjeta border border-borde bg-superficie p-4"
            >
              <div className="min-w-0">
                <p className="font-semibold text-tinta">
                  {u.nombre}
                  {u.id === user?.userId && <span className="text-tinta-sue"> · eres tú</span>}
                </p>
                <p className="text-sm text-tinta-sue">
                  {u.username} · {u.rolEtiqueta}
                  {!u.enabled && ' · desactivado'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => void alternar(u)}
                className={`toque rounded-xl px-4 text-sm font-semibold ${
                  u.enabled
                    ? 'border border-tinta/25 text-tinta'
                    : 'bg-verde text-superficie'
                }`}
              >
                {u.enabled ? 'Desactivar' : 'Reactivar'}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

function Campo({
  etiqueta,
  valor,
  onCambio,
  tipo = 'text',
  ayuda,
}: {
  etiqueta: string;
  valor: string;
  onCambio: (valor: string) => void;
  tipo?: string;
  ayuda?: string;
}) {
  return (
    <label className="block">
      <span className="text-sm font-medium text-tinta">{etiqueta}</span>
      <input
        type={tipo}
        value={valor}
        onChange={(e) => onCambio(e.target.value)}
        className="toque mt-1 w-full rounded-xl border border-borde bg-fondo px-3 text-base text-tinta"
      />
      {ayuda && <span className="mt-1 block text-xs text-tinta-sue">{ayuda}</span>}
    </label>
  );
}
