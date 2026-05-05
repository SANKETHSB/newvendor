import api from './axiosInstance';
import type { ApiResponse, AuditAction, AuditLog, PageResponse } from '../types';

export interface AuditLogFilters {
  entityType?: string;
  userId?: number;
  action?: AuditAction;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export const auditLogService = {
  list: (f: AuditLogFilters = {}) => {
    const q = new URLSearchParams();
    if (f.entityType) q.append('entityType', f.entityType);
    if (f.userId) q.append('userId', String(f.userId));
    if (f.action) q.append('action', f.action);
    if (f.from) q.append('from', f.from);
    if (f.to) q.append('to', f.to);
    q.append('page', String(f.page ?? 0));
    q.append('size', String(f.size ?? 20));
    return api.get<ApiResponse<PageResponse<AuditLog>>>(`/audit-logs?${q}`).then((r) => r.data.data);
  },

  exportCsv: (f: AuditLogFilters = {}) => {
    const q = new URLSearchParams();
    if (f.entityType) q.append('entityType', f.entityType);
    if (f.userId) q.append('userId', String(f.userId));
    if (f.action) q.append('action', f.action);
    if (f.from) q.append('from', f.from);
    if (f.to) q.append('to', f.to);
    return api.get(`/audit-logs/export?${q}`, { responseType: 'blob' });
  },
};
