import api from './axiosInstance';
import type { ApiResponse, Permission, Role, RoleCreateRequest } from '../types';

export const roleService = {
  list: () => api.get<ApiResponse<Role[]>>('/roles').then((r) => r.data.data),
  create: (req: RoleCreateRequest) =>
    api.post<ApiResponse<Role>>('/roles', req).then((r) => r.data.data),
  update: (id: number, req: RoleCreateRequest) =>
    api.put<ApiResponse<Role>>(`/roles/${id}`, req).then((r) => r.data.data),
  delete: (id: number) => api.delete<ApiResponse<void>>(`/roles/${id}`).then((r) => r.data),
  permissions: () => api.get<ApiResponse<Permission[]>>('/permissions').then((r) => r.data.data),
};
