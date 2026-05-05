import api from './axiosInstance';

export const exportService = {
  vendors: (format: 'csv' | 'excel' = 'csv') =>
    api.get(`/exports/vendors?format=${format}`, { responseType: 'blob' }),
  rfqComparison: (rfqId: number) =>
    api.get(`/exports/rfqs/${rfqId}/comparison`, { responseType: 'blob' }),
  purchaseOrders: () =>
    api.get(`/exports/purchase-orders`, { responseType: 'blob' }),
};

export function downloadBlob(data: BlobPart, filename: string, type = 'application/octet-stream') {
  const blob = new Blob([data], { type });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
