import api from './axiosInstance';
import type {
  ApiResponse, PageResponse, Vendor, VendorRegistrationRequest, VendorStatus, VendorSummary,
} from '../types';

export interface ApprovalHistoryEntry {
  timestamp: string;
  action: 'REGISTER' | 'APPROVE' | 'REJECT';
  actorUserId: number;
  actorName: string;
  fromStatus: string | null;
  toStatus: string | null;
}

export interface ApprovalTimeMetrics {
  sampleSize: number;
  averageHours: number;
  medianHours: number;
}

export const vendorService = {
  register: (req: VendorRegistrationRequest) =>
    api.post<ApiResponse<Vendor>>('/vendors/register', req).then((r) => r.data.data),

  getAll: (status?: VendorStatus, page = 0, size = 10) => {
    const q = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) q.append('status', status);
    return api.get<ApiResponse<PageResponse<Vendor>>>(`/vendors?${q}`).then((r) => r.data.data);
  },

  approvedSummaries: () =>
    api.get<ApiResponse<VendorSummary[]>>('/vendors/approved-summary').then((r) => r.data.data),

  search: (keyword: string, page = 0, size = 10) =>
    api.get<ApiResponse<PageResponse<Vendor>>>(`/vendors/search?keyword=${encodeURIComponent(keyword)}&page=${page}&size=${size}`)
      .then((r) => r.data.data),

  getById: (id: number) => api.get<ApiResponse<Vendor>>(`/vendors/${id}`).then((r) => r.data.data),
  getMine: () => api.get<ApiResponse<Vendor>>('/vendors/me').then((r) => r.data.data),

  update: (id: number, payload: Partial<Vendor>) =>
    api.put<ApiResponse<Vendor>>(`/vendors/${id}`, payload).then((r) => r.data.data),

  approve: (id: number, comments: string) =>
    api.put<ApiResponse<Vendor>>(`/vendors/${id}/approve`, { comments }).then((r) => r.data.data),

  reject: (id: number, comments: string) =>
    api.put<ApiResponse<Vendor>>(`/vendors/${id}/reject`, { comments }).then((r) => r.data.data),

  approvalHistory: (id: number) =>
    api.get<ApiResponse<ApprovalHistoryEntry[]>>(`/vendors/${id}/approval-history`).then((r) => r.data.data),

  approvalTimeMetrics: () =>
    api.get<ApiResponse<ApprovalTimeMetrics>>('/vendors/metrics/approval-time').then((r) => r.data.data),
};
