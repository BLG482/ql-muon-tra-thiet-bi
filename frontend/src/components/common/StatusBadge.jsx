import { STATUS_LABELS, STATUS_STYLES } from '../../utils/constants';

export default function StatusBadge({ status }) {
  const style =
    STATUS_STYLES[status] || 'bg-slate-50 text-slate-700 border border-slate-200';
  return (
    <span
      className={`inline-flex whitespace-nowrap items-center rounded-sm px-2 py-0.5 text-[11px] font-medium leading-4 ${style}`}
    >
      {STATUS_LABELS[status] || status}
    </span>
  );
}
