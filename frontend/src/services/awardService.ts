import api from './axiosInstance';
import type { ApiResponse, RFQAward, RFQAwardRequest } from '../types';

export const awardService = {
  award: (req: RFQAwardRequest) =>
    api.post<ApiResponse<RFQAward>>('/awards', req).then((r) => r.data.data),

  byRFQ: (rfqId: number) =>
    api.get<ApiResponse<RFQAward>>(`/awards/rfq/${rfqId}`).then((r) => r.data.data),
};
