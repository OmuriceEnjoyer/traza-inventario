import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useForm, useWatch } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Check, Copy } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuth } from '../contexts/AuthContext';
import { mensajeDeError } from '../api/errores';

const schema = z.object({
  nombre: z.string().min(2, 'Nombre requerido'),
  email: z.string().email('Email inválido'),
  password: z
    .string()
    .min(8, 'Mínimo 8 caracteres')
    .regex(/^(?=.*[A-Za-z])(?=.*\d).+$/, 'Debe contener al menos una letra y un número'),
  empresaNombre: z.string().min(2, 'Pon el nombre de tu restaurante'),
});

type FormData = z.infer<typeof schema>;

function toUsername(nombre: string): string {
  return nombre.trim().replace(/\s+/g, '').toLowerCase();
}

export function Register() {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState('');
  const [copiado, setCopiado] = useState(false);

  const { register, handleSubmit, control, formState: { errors, isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(schema),
  });

  const nombreValue = useWatch({ control, name: 'nombre', defaultValue: '' });
  const usernamePreview = toUsername(nombreValue);

  /* El portapapeles solo existe en https y en localhost; en lo demás, que al
     menos quede seleccionable a mano. */
  const copiarUsuario = async () => {
    try {
      await navigator.clipboard.writeText(usernamePreview);
      setCopiado(true);
      setTimeout(() => setCopiado(false), 2000);
    } catch {
      toast.error('No se pudo copiar. Anótalo a mano.');
    }
  };

  const onSubmit = async (data: FormData) => {
    try {
      setError('');
      const parts = data.nombre.trim().split(/\s+/);
      const firstName = parts[0];
      const lastName = parts.length > 1 ? parts.slice(1).join(' ') : parts[0];
      const username = toUsername(data.nombre);
      await registerUser({ username, firstName, lastName, email: data.email, password: data.password, empresaNombre: data.empresaNombre });
      navigate('/');
    } catch (err) {
      setError(mensajeDeError(err, 'No se pudo crear la cuenta'));
    }
  };

  return (
    <div className="min-h-screen bg-fondo flex items-center justify-center p-4">
      <div className="bg-superficie rounded-2xl shadow-none border border-borde w-full max-w-md p-8">
        <div className="text-center mb-8">
          <h1 className="font-display text-3xl font-bold text-tinta">Traza</h1>
          <p className="text-tinta-sue text-sm mt-1">Crea la cuenta de tu restaurante</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Tu nombre completo</label>
            <input
              {...register('nombre')}
              type="text"
              placeholder="Rafael Castillo"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte"
            />
            {errors.nombre && <p className="text-rojo text-xs mt-1">{errors.nombre.message}</p>}
            {usernamePreview.length > 0 && (
              <div className="mt-2 rounded-lg border border-borde bg-ambar-sue p-3">
                <p className="text-sm text-tinta">Con este usuario vas a entrar:</p>
                <div className="flex items-start gap-2 mt-1">
                  <span className="font-mono text-xl font-bold text-tinta break-all flex-1">
                    {usernamePreview}
                  </span>
                  <button
                    type="button"
                    onClick={copiarUsuario}
                    className="shrink-0 flex items-center gap-1 px-3 min-h-11 rounded-lg border border-borde bg-superficie text-sm font-medium text-tinta hover:bg-fondo focus:outline-none focus:ring-2 focus:ring-acento-fuerte"
                  >
                    {copiado ? <Check size={16} /> : <Copy size={16} />}
                    {copiado ? 'Copiado' : 'Copiar'}
                  </button>
                </div>
                <p className="text-xs text-tinta-sue mt-1">No es tu email. Anótalo.</p>
              </div>
            )}
          </div>

          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Email</label>
            <input
              {...register('email')}
              type="email"
              placeholder="tu@email.com"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte"
            />
            {errors.email && <p className="text-rojo text-xs mt-1">{errors.email.message}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Contraseña</label>
            <input
              {...register('password')}
              type="password"
              placeholder="••••••••"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte"
            />
            {errors.password && <p className="text-rojo text-xs mt-1">{errors.password.message}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Nombre de tu restaurante</label>
            <input
              {...register('empresaNombre')}
              type="text"
              placeholder="Pollería El Buen Sabor"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte"
            />
            {errors.empresaNombre && <p className="text-rojo text-xs mt-1">{errors.empresaNombre.message}</p>}
          </div>

          {error && (
            <div className="bg-rojo-sue border border-rojo/30 text-tinta text-sm px-3 py-2 rounded-lg">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={isSubmitting}
            className="toque w-full rounded-xl bg-verde px-4 text-sm font-semibold text-superficie transition-colors hover:bg-verde/90 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isSubmitting ? 'Creando cuenta...' : 'Crear cuenta'}
          </button>
        </form>

        <p className="text-center text-sm text-tinta-sue mt-6">
          ¿Ya tienes cuenta?{' '}
          <Link to="/login" className="text-acento-fuerte hover:underline font-medium">
            Inicia sesión
          </Link>
        </p>
      </div>
    </div>
  );
}
