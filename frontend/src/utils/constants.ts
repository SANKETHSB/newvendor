export const APP_NAME = 'VMS';
export const APP_FULL_NAME = 'Smart Vendor & Procurement Management System';

export const VENDOR_STATUS_LABEL: Record<string, string> = {
  PENDING_APPROVAL: 'Pending Approval',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  NON_COMPLIANT: 'Non-Compliant',
  SUSPENDED: 'Suspended',
};

export const RFQ_STATUS_LABEL: Record<string, string> = {
  OPEN: 'Open',
  CLOSED: 'Closed',
  AWARDED: 'Awarded',
  ARCHIVED: 'Archived',
};

export const PO_STATUS_LABEL: Record<string, string> = {
  GENERATED: 'Generated',
  APPROVED: 'Approved',
  SENT: 'Sent',
  RECEIVED: 'Received',
  CLOSED: 'Closed',
};

export const QUOTATION_STATUS_LABEL: Record<string, string> = {
  SUBMITTED: 'Submitted',
  UNDER_EVALUATION: 'Under Evaluation',
  ACCEPTED: 'Accepted',
  REJECTED: 'Rejected',
};

export const ROLE_LABEL: Record<string, string> = {
  ADMIN: 'Admin',
  PROCUREMENT_MANAGER: 'Procurement Manager',
  VENDOR: 'Vendor',
  COMPLIANCE_OFFICER: 'Compliance Officer',
};
