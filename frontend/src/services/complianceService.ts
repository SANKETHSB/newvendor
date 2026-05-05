import api from './axiosInstance';
import type { ApiResponse, ComplianceDocument, ComplianceSummary } from '../types';

export const complianceService = {
  upload: (vendorId: number, file: File, documentName: string, issueDate: string, expiryDate: string) => {
    const fd = new FormData();
    fd.append('file', file);
    fd.append('documentName', documentName);
    fd.append('issueDate', issueDate);
    fd.append('expiryDate', expiryDate);
    return api.post<ApiResponse<ComplianceDocument>>(`/vendors/${vendorId}/documents`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then((r) => r.data.data);
  },

  list: (vendorId: number) =>
    api.get<ApiResponse<ComplianceDocument[]>>(`/vendors/${vendorId}/documents`).then((r) => r.data.data),

  download: (vendorId: number, docId: number) =>
    api.get(`/vendors/${vendorId}/documents/${docId}/download`, { responseType: 'blob' }),

  summary: () =>
    api.get<ApiResponse<ComplianceSummary>>('/compliance/summary').then((r) => r.data.data),
};
