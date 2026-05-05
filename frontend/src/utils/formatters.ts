export function formatDate(d: string | Date | null | undefined): string {
  if (!d) return '-';
  try {
    const date = typeof d === 'string' ? new Date(d) : d;
    return date.toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' });
  } catch { return String(d); }
}

export function formatDateTime(d: string | Date | null | undefined): string {
  if (!d) return '-';
  try {
    const date = typeof d === 'string' ? new Date(d) : d;
    return date.toLocaleString(undefined, {
      year: 'numeric', month: 'short', day: 'numeric',
      hour: '2-digit', minute: '2-digit',
    });
  } catch { return String(d); }
}

export function formatCurrency(amount: number | null | undefined, currency = 'INR'): string {
  if (amount == null) return '-';
  try {
    return new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount);
  } catch {
    return `${currency} ${amount.toFixed(2)}`;
  }
}

export function formatNumber(n: number | null | undefined): string {
  if (n == null) return '-';
  return new Intl.NumberFormat().format(n);
}

export function formatPercent(n: number | null | undefined): string {
  if (n == null) return '-';
  return `${(n * 100).toFixed(1)}%`;
}

export function truncate(s: string, max = 60) {
  if (!s) return '';
  return s.length <= max ? s : s.slice(0, max - 1) + '…';
}
