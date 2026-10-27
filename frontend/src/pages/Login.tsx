import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useAuth } from '../contexts/AuthContext';
import { mensajeDeError } from '../api/errores';

const schema = z.object({
  username: z.string().min(1, 'Usuario requerido'),
  password: z.string().min(1, 'Contraseña requerida'),
});

type FormData = z.infer<typeof schema>;

export function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState('');

  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm<FormData>({
    resolver: zodResolver(schema),
  });

  const onSubmit = async (data: FormData) => {
    try {
      setError('');
      await login(data.username, data.password);
      navigate('/');
    } catch (err) {
      setError(mensajeDeError(err, 'Usuario o contraseña incorrectos'));
    }
  };

  return (
    <div className="min-h-screen bg-fondo flex items-center justify-center p-4">
      <div className="bg-superficie rounded-2xl shadow-none border border-borde w-full max-w-md p-8">
        <div className="text-center mb-8">
          <h1 className="font-display text-3xl font-bold text-tinta">Traza</h1>
          <p className="text-tinta-sue text-sm mt-1">Entra a tu restaurante</p>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Usuario</label>
            <input
              {...register('username')}
              type="text"
              placeholder="tu_usuario"
              autoComplete="username"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte focus:border-transparent"
            />
            {errors.username && <p className="text-rojo text-xs mt-1">{errors.username.message}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-tinta mb-1">Contraseña</label>
            <input
              {...register('password')}
              type="password"
              placeholder="••••••••"
              autoComplete="current-password"
              className="w-full px-3 py-2 border border-borde rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-acento-fuerte focus:border-transparent"
            />
            {errors.password && <p className="text-rojo text-xs mt-1">{errors.password.message}</p>}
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
            {isSubmitting ? 'Iniciando sesión...' : 'Iniciar sesión'}
          </button>
        </form>

        <p className="text-center text-sm text-tinta-sue mt-6">
          ¿Todavía no tienes cuenta?{' '}
          <Link to="/registro" className="text-acento-fuerte hover:underline font-medium">
            Regístrate
          </Link>
        </p>
      </div>
    </div>
  );
}
