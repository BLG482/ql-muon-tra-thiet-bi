import { STATUS_LABELS, STATUS_STYLES } from '../../utils/constants';

export default function StatusBadge({ status }) {
  const style = STATUS_STYLES[status] || 'bg-[#F3F4F6] text-[#4B5563]';
  return (
    <span
      className={`inline-flex whitespace-nowrap items-center rounded-full px-2.5 py-0.5 text-[11.5px] font-medium leading-4 ${style}`}
    >
      {STATUS_LABELS[status] || status}
    </span>
  );
}
