import { useEffect } from 'react';
import { X } from 'lucide-react';

export default function ModalShell({ title, subtitle, onClose, wide = false, children }) {
  useEffect(() => {
    const handleKey = (e) => {
      if (e.key === 'Escape') onClose?.();
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4 backdrop-blur-[1px]"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose?.();
      }}
      role="dialog"
      aria-modal="true"
    >
      <div
        className={`modal-panel max-h-[calc(100dvh-2rem)] w-full overflow-y-auto overscroll-contain rounded border border-[#D8DCE3] bg-white shadow-xl ${
          wide ? 'max-w-2xl' : 'max-w-md'
        }`}
      >
        <div className="flex items-start justify-between gap-3 border-t-[3px] border-b border-t-[#C8102E] border-b-[#E8EBF0] px-5 py-3">
          <div className="min-w-0">
            <h3 className="text-sm font-semibold text-[#1D2126]">{title}</h3>
            {subtitle && <p className="mt-0.5 text-xs text-[#5C6370]">{subtitle}</p>}
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Đóng hộp thoại"
            className="rounded p-1 text-neutral-400 transition hover:bg-neutral-100 hover:text-[#1D2126]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
