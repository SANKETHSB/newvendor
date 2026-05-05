import api from './axiosInstance';
import type {
  ApiResponse, PageResponse, RFQ, RFQCreateRequest, RFQRevision, RFQStatus, RFQUpdateRequest,
} from '../types';

export const rfqService = {
  create: (req: RFQCreateRequest) => api.post<ApiResponse<RFQ>>('/rfqs', req).then((r) => r.data.data),

  getAll: (status?: RFQStatus, page = 0, size = 10) => {
    const q = new URLSearchParams({ page: String(page), size: String(size) });
    if (status) q.append('status', status);
    return api.get<ApiResponse<PageResponse<RFQ>>>(`/rfqs?${q}`).then((r) => r.data.data);
  },

  getById: (id: number) => api.get<ApiResponse<RFQ>>(`/rfqs/${id}`).then((r) => r.data.data),

  update: (id: number, req: RFQUpdateRequest) =>
    api.put<ApiResponse<RFQ>>(`/rfqs/${id}`, req).then((r) => r.data.data),

  myAssigned: (page = 0, size = 10) =>
    api.get<ApiResponse<PageResponse<RFQ>>>(`/rfqs/my-assigned?page=${page}&size=${size}`)
      .then((r) => r.data.data),

  revisions: (id: number) =>
    api.get<ApiResponse<RFQRevision[]>>(`/rfqs/${id}/revisions`).then((r) => r.data.data),

  checkDuplicate: (title: string) =>
    api.get<ApiResponse<RFQ[]>>(`/rfqs/check-duplicate?title=${encodeURIComponent(title)}`)
      .then((r) => r.data.data),

  uploadAttachment: (id: number, file: File) => {
    const formData = new FormData();
    formData.append('file', file);
    return api.post<ApiResponse<string>>(`/rfqs/${id}/attachment`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then((r) => r.data.data);
  },

  downloadAttachment: (id: number) =>
    api.get(`/rfqs/${id}/attachment`, { responseType: 'blob' }).then((r) => r.data),
};
