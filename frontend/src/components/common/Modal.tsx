import { X } from 'lucide-react';
import type { ReactNode } from 'react';
import { useEffect } from 'react';

interface ModalProps {
  open: boolean;
  onClose: () => void;
  title?: string;
  children: ReactNode;
  size?: 'sm' | 'md' | 'lg' | 'xl';
  footer?: ReactNode;
}

const SIZES: Record<NonNullable<ModalProps['size']>, string> = {
  sm: 'max-w-md',
  md: 'max-w-lg',
  lg: 'max-w-2xl',
  xl: 'max-w-4xl',
};

export function Modal({ open, onClose, title, children, size = 'md', footer }: ModalProps) {
  useEffect(() => {
    if (!open) return;
    const onEsc = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose(); };
    document.addEventListener('keydown', onEsc);
    document.body.style.overflow = 'hidden';
    return () => {
      document.removeEventListener('keydown', onEsc);
      document.body.style.overflow = '';
    };
  }, [open, onClose]);

  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 animate-fade-in">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className={`relative w-full ${SIZES[size]} card max-h-[90vh] overflow-hidden flex flex-col animate-slide-up`}>
        {title && (
          <div className="card-header flex items-center justify-between">
            <h2 className="font-semibold text-lg">{title}</h2>
            <button onClick={onClose} className="btn-ghost p-1 rounded">
              <X size={18} />
            </button>
          </div>
        )}
        <div className="card-body overflow-y-auto flex-1">{children}</div>
        {footer && <div className="border-t px-6 py-3 flex justify-end gap-2 bg-slate-50 dark:bg-slate-900/50">{footer}</div>}
      </div>
    </div>
  );
}
