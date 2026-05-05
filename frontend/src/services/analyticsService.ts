import api from './axiosInstance';
import type { ApiResponse, PageResponse, ProcurementDashboard, VendorAnalytics } from '../types';

export const analyticsService = {
  dashboard: () =>
    api.get<ApiResponse<ProcurementDashboard>>('/analytics/dashboard').then((r) => r.data.data),
  vendor: (vendorId: number) =>
    api.get<ApiResponse<VendorAnalytics>>(`/analytics/vendor/${vendorId}`).then((r) => r.data.data),
  spend: (from?: string, to?: string) => {
    const q = new URLSearchParams();
    if (from) q.append('from', from);
    if (to) q.append('to', to);
    return api.get<ApiResponse<number>>(`/analytics/spend?${q}`).then((r) => r.data.data);
  },
  vendorRankings: (page = 0, size = 10) =>
    api.get<ApiResponse<PageResponse<VendorAnalytics>>>(`/analytics/vendor-rankings?page=${page}&size=${size}`)
      .then((r) => r.data.data),
};
