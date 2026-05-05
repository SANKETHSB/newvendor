import api from './axiosInstance';
import type { ApiResponse, Notification, PageResponse } from '../types';

export const notificationService = {
  list: (isRead?: boolean, page = 0, size = 20) => {
    const q = new URLSearchParams({ page: String(page), size: String(size) });
    if (isRead !== undefined) q.append('isRead', String(isRead));
    return api.get<ApiResponse<PageResponse<Notification>>>(`/notifications?${q}`).then((r) => r.data.data);
  },
  markRead: (id: number) => api.put<ApiResponse<void>>(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.put<ApiResponse<void>>('/notifications/read-all').then((r) => r.data),
  unreadCount: () => api.get<ApiResponse<number>>('/notifications/unread-count').then((r) => r.data.data),
};
