export function loanDisplayStatus(loan) {
  return loan.choThanhToan ? 'ChoThanhToan' : loan.trangThaiPhieu;
}

export function formatCurrencyVND(amount) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount ?? 0);
}

export function formatDateTimeVN(value) {
  if (!value) return '—';
  return new Intl.DateTimeFormat('vi-VN', {
    dateStyle: 'short',
    timeStyle: 'short',
  }).format(new Date(value));
}
