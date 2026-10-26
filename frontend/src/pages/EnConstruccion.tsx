import { PageHeader } from '../components/ui/PageHeader';
import { EmptyState } from '../components/ui/EmptyState';

/**
 * Pantalla provisional de F1. Cada seccion la reemplaza su pagina real:
 * Inicio y Stock en F4a, Alertas y Compras en F4b.
 */
export function EnConstruccion({ seccion }: { seccion: string }) {
  return (
    <div>
      <PageHeader title={seccion} description="Esta pantalla todavia no esta hecha." />
      <EmptyState
        message="Aun no hay nada por aqui"
        description="La sesion ya funciona. Esta seccion se construye en las proximas fases."
      />
    </div>
  );
}
