import api from './axiosInstance';
import type { ApiResponse, PageResponse, User, UserCreateRequest, UserUpdateRequest } from '../types';

export const userService = {
  getAll: (page = 0, size = 10) =>
    api.get<ApiResponse<PageResponse<User>>>(`/users?page=${page}&size=${size}`).then((r) => r.data.data),
  getById: (id: number) => api.get<ApiResponse<User>>(`/users/${id}`).then((r) => r.data.data),
  create: (req: UserCreateRequest) => api.post<ApiResponse<User>>('/users', req).then((r) => r.data.data),
  update: (id: number, req: UserUpdateRequest) =>
    api.put<ApiResponse<User>>(`/users/${id}`, req).then((r) => r.data.data),
  deactivate: (id: number) => api.put<ApiResponse<void>>(`/users/${id}/deactivate`).then((r) => r.data),
  unlock: (id: number) => api.put<ApiResponse<void>>(`/users/${id}/unlock`).then((r) => r.data),
};
