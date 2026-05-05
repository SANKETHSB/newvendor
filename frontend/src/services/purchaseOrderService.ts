import api from './axiosInstance';
import type {
  ApiResponse, PageResponse, POCreateRequest, POStatus, PurchaseOrder,
} from '../types';

export const purchaseOrderService = {
  create: (req: POCreateRequest) =>
    api.post<ApiResponse<PurchaseOrder>>('/purchase-orders', req).then((r) => r.data.data),

  getAll: (status?: POStatus, page = 0, size = 10) => {
    const q = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) q.append('status', status);
    return api.get<ApiResponse<PageResponse<PurchaseOrder>>>(`/purchase-orders?${q}`).then((r) => r.data.data);
  },

  getById: (id: number) =>
    api.get<ApiResponse<PurchaseOrder>>(`/purchase-orders/${id}`).then((r) => r.data.data),

  updateStatus: (id: number, status: POStatus) =>
    api.put<ApiResponse<PurchaseOrder>>(`/purchase-orders/${id}/status`, { status }).then((r) => r.data.data),

  download: (id: number) =>
    api.get(`/purchase-orders/${id}/download`, { responseType: 'blob' }),

  byVendor: (vendorId: number) =>
    api.get<ApiResponse<PurchaseOrder[]>>(`/purchase-orders/vendor/${vendorId}`).then((r) => r.data.data),
};
