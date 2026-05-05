import { ChevronLeft, ChevronRight } from 'lucide-react';

interface PaginationProps {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
}

export function Pagination({ page, totalPages, onChange }: PaginationProps) {
  if (totalPages <= 1) return null;
  return (
    <div className="flex items-center justify-between py-3 px-1 text-sm">
      <span className="text-slate-500 dark:text-slate-400">
        Page <strong>{page + 1}</strong> of <strong>{totalPages}</strong>
      </span>
      <div className="flex gap-1">
        <button
          className="btn-secondary px-2 py-1"
          disabled={page === 0}
          onClick={() => onChange(page - 1)}
        >
          <ChevronLeft size={16} /> Prev
        </button>
        <button
          className="btn-secondary px-2 py-1"
          disabled={page >= totalPages - 1}
          onClick={() => onChange(page + 1)}
        >
          Next <ChevronRight size={16} />
        </button>
      </div>
    </div>
  );
}
