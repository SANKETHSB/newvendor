import api from './axiosInstance';
import type { ApiResponse, Quotation, QuotationSubmitRequest } from '../types';

export const quotationService = {
  submit: (req: QuotationSubmitRequest) =>
    api.post<ApiResponse<Quotation>>('/quotations', req).then((r) => r.data.data),

  byRFQ: (rfqId: number) =>
    api.get<ApiResponse<Quotation[]>>(`/quotations/rfq/${rfqId}`).then((r) => r.data.data),

  byId: (id: number) => api.get<ApiResponse<Quotation>>(`/quotations/${id}`).then((r) => r.data.data),

  mine: () => api.get<ApiResponse<Quotation[]>>('/quotations/my-quotations').then((r) => r.data.data),
};
