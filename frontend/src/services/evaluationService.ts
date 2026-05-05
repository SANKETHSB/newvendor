import api from './axiosInstance';
import type {
  ApiResponse, EvaluationRequest, EvaluationWeightRequest,
  EvaluationWeight, QuotationComparison, QuotationEvaluation,
} from '../types';

export const evaluationService = {
  evaluate: (req: EvaluationRequest) =>
    api.post<ApiResponse<QuotationEvaluation>>('/evaluations', req).then((r) => r.data.data),

  byRFQ: (rfqId: number) =>
    api.get<ApiResponse<QuotationEvaluation[]>>(`/evaluations/rfq/${rfqId}`).then((r) => r.data.data),

  comparison: (rfqId: number) =>
    api.get<ApiResponse<QuotationComparison>>(`/evaluations/rfq/${rfqId}/comparison`).then((r) => r.data.data),

  setWeights: (rfqId: number, w: EvaluationWeightRequest) =>
    api.post<ApiResponse<EvaluationWeight>>(`/evaluations/rfq/${rfqId}/weights`, w).then((r) => r.data.data),

  recalc: (rfqId: number) =>
    api.put<ApiResponse<void>>(`/evaluations/rfq/${rfqId}/recalculate`).then((r) => r.data),
};
