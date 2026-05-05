import type { ReactNode } from 'react';

interface BadgeProps {
  children: ReactNode;
  variant?: 'success' | 'warning' | 'danger' | 'info' | 'neutral';
  className?: string;
}

const STATUS_VARIANT: Record<string, BadgeProps['variant']> = {
  // Vendor
  APPROVED: 'success',
  PENDING_APPROVAL: 'warning',
  REJECTED: 'danger',
  NON_COMPLIANT: 'danger',
  SUSPENDED: 'danger',
  // RFQ
  OPEN: 'info',
  CLOSED: 'neutral',
  AWARDED: 'success',
  ARCHIVED: 'neutral',
  // Quotation
  SUBMITTED: 'info',
  UNDER_EVALUATION: 'warning',
  ACCEPTED: 'success',
  // PO
  GENERATED: 'info',
  SENT: 'info',
  RECEIVED: 'success',
  // Compliance
  VALID: 'success',
  EXPIRING_SOON: 'warning',
  EXPIRED: 'danger',
};

export function Badge({ children, variant = 'neutral', className = '' }: BadgeProps) {
  return <span className={`badge-${variant} ${className}`}>{children}</span>;
}

export function StatusBadge({ status }: { status: string }) {
  const v = STATUS_VARIANT[status] ?? 'neutral';
  const label = status.replace(/_/g, ' ');
  return <Badge variant={v}>{label}</Badge>;
}
