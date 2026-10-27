import { Inbox } from 'lucide-react';

interface EmptyStateProps {
  message: string;
  description?: string;
}

export function EmptyState({ message, description }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center rounded-tarjeta border border-dashed border-borde bg-superficie/60 px-6 py-14 text-center">
      <Inbox size={36} className="mb-3 text-tinta-sue/50" aria-hidden />
      <p className="font-medium text-tinta">{message}</p>
      {description && <p className="mt-1 max-w-sm text-sm text-tinta-sue">{description}</p>}
    </div>
  );
}
